"""Run the local offline Gradle matrix using the project toolchains."""

import argparse
import json
import os
from pathlib import Path
import subprocess
import sys


PROJECT = Path(__file__).resolve().parents[1]
TOOLCHAINS = Path(
    os.environ.get("YAGENS_MOBS_TOOLCHAINS") or PROJECT.parent / "_toolchains" / PROJECT.name
).resolve()
PLATFORMS = json.loads((PROJECT / "gradle/platforms.json").read_text(encoding="utf-8"))
TARGETS = {platform["directory"]: platform for platform in PLATFORMS.values()}
LOG_DIR = PROJECT / "build/reports/offline-regression"
GECKOLIB_INIT = PROJECT / "gradle/offline-geckolib.init.gradle"


def java_home(version):
    override = os.environ.get(f"JAVA_HOME_{version}_X64")
    if override:
        return Path(override).resolve()
    if version == 25:
        return TOOLCHAINS / "jdk25"
    if os.name == "nt":
        installations = {
            17: "jdk-17.0.12.7-hotspot",
            21: "jdk-21.0.7.6-hotspot",
        }
        return Path("C:/Program Files/Microsoft") / installations[version]
    raise RuntimeError(f"Set JAVA_HOME_{version}_X64 to the Java {version} installation")


def gradle_home(target):
    if target == "neoforge-26.1.2":
        return Path(os.environ.get("YAGENS_MOBS_NEOFORGE_2612_GRADLE_HOME")
                    or os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle").resolve()
    return TOOLCHAINS / "gradle" / ("neoforge" if target == "neoforge-1.21.1" else "forge-fabric")


def maven_dir(repository):
    return TOOLCHAINS / "maven" / repository


def gradle_environment(target, *, runtime_jei=False):
    version = TARGETS[target]["javaVersion"]
    neo = target.startswith("neoforge-")
    temp = TOOLCHAINS / "java-temp"
    temp.mkdir(parents=True, exist_ok=True)
    repositories = {
        "geckolibRepository": "geckolib",
        "jeiRepository": "storage-compat" if neo and not runtime_jei else "jei",
        "storageCompatRepository": "storage-compat",
        "storagePortRepository": "storage-ports",
        "farmersDelightRepository": (
            "farmers-delight-modern" if target in ("fabric-1.21.11", "fabric-26.3") else "storage-compat"
        ),
    }
    if target == "fabric-26.4":
        # This target's dependencies are cached under their published repository coordinates.
        repositories = {}
    if target == "neoforge-26.1.2":
        repositories = dict.fromkeys(
            ("geckolibRepository", "storageCompatRepository", "farmersDelightRepository"), target
        )
    java = java_home(version)
    environment = {
        **os.environ,
        "YAGENS_MOBS_TOOLCHAINS": str(TOOLCHAINS),
        "GRADLE_USER_HOME": str(gradle_home(target)),
        "JAVA_HOME": str(java),
        "JAVA_TOOL_OPTIONS": (
            f'{os.environ.get("JAVA_TOOL_OPTIONS", "")} -Duser.language=en -Duser.country=US '
            f'-XX:ActiveProcessorCount=4 "-Djava.io.tmpdir={temp}"'
        ).strip(),
        "TMP": str(temp),
        "TEMP": str(temp),
        **{f"JAVA_HOME_{jdk}_X64": str(java_home(jdk)) for jdk in (17, 21, 25)},
        **{f"ORG_GRADLE_PROJECT_{key}": maven_dir(repo).as_uri() + "/" for key, repo in repositories.items()},
        "ORG_GRADLE_PROJECT_offlineNeoGeckoRepository": maven_dir("geckolib-neoforge").as_uri() + "/",
    }
    binary = java / "bin" / ("java.exe" if os.name == "nt" else "java")
    if not binary.is_file():
        raise RuntimeError(f"Java {version} executable is missing at {binary}")
    if not (gradle_home(target) / "caches").is_dir():
        raise RuntimeError(f"Offline Gradle user home is missing at {gradle_home(target)}")
    return environment


def gradle_wrapper():
    return ["cmd.exe", "/d", "/c", "gradlew.bat"] if os.name == "nt" else ["bash", "./gradlew"]


def run_gradle(project, target, tasks, log, *, add_init=False, extra=()):
    command = gradle_wrapper() + [
        "--offline", "--no-daemon", "--no-configuration-cache", "--no-parallel",
        "--no-problems-report", "--max-workers=2", "--console=plain",
    ]
    if add_init and target.startswith("neoforge-"):
        command += ["-I", str(GECKOLIB_INIT)]
    environment = gradle_environment(target, runtime_jei="-PwithJei" in extra)
    print(f"{target} {', '.join(tasks)} via {gradle_home(target)}", flush=True)
    if log is None:
        subprocess.run(command + list(extra) + tasks, cwd=project, env=environment, check=True)
        return
    log.parent.mkdir(parents=True, exist_ok=True)
    with log.open("w", encoding="utf-8") as stream:
        result = subprocess.run(
            command + list(extra) + tasks, cwd=project, env=environment,
            stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
        )
    if result.returncode:
        raise RuntimeError(f"Gradle exited with code {result.returncode}. See {log}")
    print(f"Passed. Log: {log}", flush=True)


def collect_release(log_dir):
    # Each platform was built using its own Gradle user home before release collection.
    exclusions = [arg for key in PLATFORMS for arg in ("-x", f"build{key}")]
    run_gradle(PROJECT, "neoforge-1.21.1", ["collectReleaseJars"], log_dir / "collect-release.log", extra=exclusions)
    subprocess.run([sys.executable, str(PROJECT / "scripts/verify.py"), "--project", str(PROJECT), "--release"], check=True)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target", action="append", choices=TARGETS, help="Select a platform. Repeat for multiple targets.")
    parser.add_argument("--task", default="build", help="Run one Gradle task. Defaults to build.")
    parser.add_argument("--gradle-arg", action="append", default=[], help="Pass one extra Gradle argument.")
    parser.add_argument("--log-dir", type=Path, default=LOG_DIR)
    parser.add_argument("--collect-only", action="store_true", help="Collect and verify already-built platform JARs.")
    options = parser.parse_args(argv)
    if options.task != "build" and len(options.target or []) != 1:
        parser.error("--task requires exactly one --target")
    if options.collect_only and (options.target or options.task != "build" or options.gradle_arg):
        parser.error("--collect-only cannot be combined with platform task options")
    targets = [target for target in TARGETS if not options.target or target in options.target]
    try:
        if not options.collect_only:
            for target in targets:
                log = None if options.task.startswith("run") else options.log_dir / f"{target}-{options.task}.log"
                run_gradle(
                    PROJECT / "platforms" / target, target, [options.task], log,
                    add_init=True, extra=options.gradle_arg,
                )
        if options.collect_only or (not options.target and options.task == "build"):
            collect_release(options.log_dir)
    except (OSError, RuntimeError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"{error}\n")


if __name__ == "__main__":
    main()

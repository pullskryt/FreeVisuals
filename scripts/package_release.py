"""Package the built mod, complete sources and the unchanged companion mod set."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import zipfile
from verify_edition import verify,verify_bundle

ROOT = Path(__file__).resolve().parents[1]
BUNDLE16_SHA256 = "dc2858a7ea1d25656bbe53da2ed34dd0373731b80c672f124f66ac5667df1de2"
COMPANIONS = ["mods/IAS-9.0.8+1.21.11-fabric.jar", "mods/voicechat-fabric-1.21.11-2.6.27.jar", "mods/fabric-api-0.141.6+1.21.11.jar"]


def package(previous: Path, output: Path):
    props = dict(line.split("=", 1) for line in (ROOT / "gradle.properties").read_text().splitlines() if "=" in line)
    version = props["mod_version"]
    jar = ROOT / f"build/libs/freevisuals-{version}.jar"
    with zipfile.ZipFile(jar) as archive:
        if json.loads(archive.read("fabric.mod.json"))["version"] != version:
            raise ValueError("JAR version does not match sources")
    verify(jar,False)
    if hashlib.sha256(previous.read_bytes()).hexdigest() != BUNDLE16_SHA256:
        raise ValueError("Companion bundle checksum differs from the reviewed alpha.16 release")
    output.mkdir(parents=True, exist_ok=True)
    shutil.copy2(jar, output / jar.name)
    standard_jar=output/f"freevisuals-{version}-standard.jar"
    shutil.copy2(jar,standard_jar)
    notes_file = "beta-pre4.md" if "-beta-pre." in version else f"alpha{version.split('alpha.')[1]}.md"
    notes = (ROOT / "docs" / notes_file).read_text()
    instruction = f"FreeVisuals {version} / Minecraft 1.21.11 / Java 21\n\nУстанови Fabric Loader для Minecraft 1.21.11. Содержимое mods перенеси в папку mods игры. Удали старый JAR FreeVisuals: одновременно должна быть одна версия. Меню: Right Shift. Minecraft и Fabric Loader в архив не входят. IAS и Simple Voice Chat — отдельные необязательные моды.\n\n{notes}"
    bundle = output / f"FreeVisuals-{version}-Fabric-1.21.11.zip"
    with zipfile.ZipFile(previous) as old, zipfile.ZipFile(bundle, "w", zipfile.ZIP_DEFLATED) as new:
        for name in COMPANIONS:
            new.writestr(name, old.read(name))
        new.write(standard_jar, "mods/" + standard_jar.name)
        new.writestr("README.txt", instruction)
    verify_bundle(bundle,False)
    standard_bundle=output/f"FreeVisuals-{version}-standard-Fabric-1.21.11.zip"
    shutil.copy2(bundle,standard_bundle)
    source = output / f"FreeVisuals-{version}-source.zip"
    files = subprocess.check_output(["git", "ls-files", "-co", "--exclude-standard", "-z"], cwd=ROOT).decode().split("\0")
    with zipfile.ZipFile(source, "w", zipfile.ZIP_DEFLATED) as archive:
        for name in sorted(set(files)):
            if name and (ROOT / name).is_file():
                archive.write(ROOT / name, "FreeVisuals/" + name)
    sums = output / f"FreeVisuals-{version}-SHA256SUMS.txt"
    sums.write_text("".join(f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n" for p in [output / jar.name, standard_jar, bundle, standard_bundle, source]))
    print(f"Packaged {version}: mod JAR, complete source ZIP, companion bundle, SHA256SUMS")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--previous-bundle", type=Path, required=True)
    parser.add_argument("--output", type=Path, default=ROOT / "build/release")
    args = parser.parse_args()
    package(args.previous_bundle.resolve(), args.output.resolve())

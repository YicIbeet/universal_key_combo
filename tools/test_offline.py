#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Offline self-check for universal_key_combo 1.18.2 / Forge 40.3.11.

Locks the identity, pure-client metadata, 1.18.2 Mixin wiring (no refmap:
official + SRG selectors), the arbitrary-modifier rules and the built jar.
No game launch.
"""
from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src" / "main" / "java" / "org" / "ibeet" / "universalkeycombo"
RES = ROOT / "src" / "main" / "resources"
FAILS: list[str] = []
PASSES = 0
CHECK_NO = 0

EXPECTED_CLASSES = {
    "org/ibeet/universalkeycombo/UniversalKeyCombo.class",
    "org/ibeet/universalkeycombo/UniversalKeyComboMetadata.class",
    "org/ibeet/universalkeycombo/client/KeyComboAccess.class",
    "org/ibeet/universalkeycombo/client/KeyComboOptionsFile.class",
    "org/ibeet/universalkeycombo/client/KeyComboRegistry.class",
    "org/ibeet/universalkeycombo/client/KeyComboRules.class",
    "org/ibeet/universalkeycombo/client/KeyComboSupport.class",
    "org/ibeet/universalkeycombo/client/KeyComboTracker.class",
    "org/ibeet/universalkeycombo/mixin/ForgeKeyMappingMixin.class",
    "org/ibeet/universalkeycombo/mixin/KeyBindingMapMixin.class",
    "org/ibeet/universalkeycombo/mixin/KeyBindsScreenMixin.class",
    "org/ibeet/universalkeycombo/mixin/KeyMappingMixin.class",
    "org/ibeet/universalkeycombo/mixin/KeyboardHandlerMixin.class",
    "org/ibeet/universalkeycombo/mixin/OptionsMixin.class",
}

EXPECTED_MIXINS = {
    "ForgeKeyMappingMixin",
    "KeyBindingMapMixin",
    "KeyBindsScreenMixin",
    "KeyMappingMixin",
    "KeyboardHandlerMixin",
    "OptionsMixin",
}

EXPECTED_LANG = {"key.universal_key_combo.combo": "%s + %s"}


def check(name: str, condition: bool, detail: str = "") -> None:
    global PASSES, CHECK_NO
    CHECK_NO += 1
    if condition:
        PASSES += 1
        print(f"[PASS] {CHECK_NO:02d} {name}")
    else:
        FAILS.append(name + (f" ({detail})" if detail else ""))
        print(f"[FAIL] {CHECK_NO:02d} {name}" + (f" ({detail})" if detail else ""))


def text(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8", errors="replace")


def code_only(source: str) -> str:
    kept = []
    for line in source.splitlines():
        stripped = line.strip()
        if stripped.startswith(("*", "//", "/*", "*/")):
            continue
        kept.append(line)
    return "\n".join(kept)


def properties(rel: str) -> dict[str, str]:
    result: dict[str, str] = {}
    for line in text(rel).splitlines():
        if not line or line.lstrip().startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        result[key.strip()] = value.strip()
    return result


def find_jdk() -> tuple[Path | None, Path | None]:
    candidates = [
        Path(r"C:\Program Files\Java\jdk-17.0.4") / "bin",
        Path.home() / ".jdks" / "temurin-17" / "bin",
    ]
    for home in candidates:
        javac, java = home / "javac.exe", home / "java.exe"
        if javac.exists() and java.exists():
            return javac, java
    javac, java = shutil.which("javac"), shutil.which("java")
    if javac and java:
        return Path(javac), Path(java)
    return None, None


def pure_rules_selftest() -> tuple[bool | None, str]:
    javac, java = find_jdk()
    if javac is None:
        return None, "找不到 javac"
    out = ROOT / "build" / "selftest"
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    javac_args = [
        str(javac), "-encoding", "UTF-8", "-d", str(out),
        str(SRC / "client" / "KeyComboRules.java"),
        str(ROOT / "tools" / "selftest" / "KeyComboRulesSelfTest.java"),
    ]
    compiled = subprocess.run(javac_args, capture_output=True, encoding="utf-8", errors="replace")
    if compiled.returncode != 0:
        output = (compiled.stdout or "") + (compiled.stderr or "")
        tail = output.strip().splitlines()
        return False, (tail[-1] if tail else "javac 失败")
    run = subprocess.run(
        [str(java), "-cp", str(out), "KeyComboRulesSelfTest"],
        capture_output=True, encoding="utf-8", errors="replace",
    )
    lines = run.stdout.strip().splitlines()
    summary = lines[-1] if lines else "(no output)"
    return run.returncode == 0 and "30/30 PASS" in run.stdout, summary


def main() -> int:
    props = properties("gradle.properties")
    build_gradle = text("build.gradle")
    settings = text("settings.gradle")
    build_cmd = text("build.cmd")
    toml = text("src/main/resources/META-INF/mods.toml")
    mixins = json.loads(text("src/main/resources/universal_key_combo.mixins.json"))

    entry = text("src/main/java/org/ibeet/universalkeycombo/UniversalKeyCombo.java")
    metadata = text("src/main/java/org/ibeet/universalkeycombo/UniversalKeyComboMetadata.java")
    access = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboAccess.java")
    rules = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboRules.java")
    registry = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboRegistry.java")
    tracker = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboTracker.java")
    support = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboSupport.java")
    options_file = text("src/main/java/org/ibeet/universalkeycombo/client/KeyComboOptionsFile.java")

    key_mapping_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/KeyMappingMixin.java")
    forge_mapping_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/ForgeKeyMappingMixin.java")
    binding_map_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/KeyBindingMapMixin.java")
    screen_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/KeyBindsScreenMixin.java")
    keyboard_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/KeyboardHandlerMixin.java")
    options_mixin = text("src/main/java/org/ibeet/universalkeycombo/mixin/OptionsMixin.java")

    all_java = "\n".join(p.read_text(encoding="utf-8", errors="replace") for p in SRC.rglob("*.java"))
    mod_id = props.get("mod_id", "")
    mod_name = props.get("mod_name", "")
    group = props.get("mod_group_id", "")
    gradle_ver = props.get("mod_version", "")
    code_ver_match = re.search(r'MOD_VERSION\s*=\s*"([^"]+)"', metadata)
    code_ver = code_ver_match.group(1) if code_ver_match else ""

    # --- identity / versions ------------------------------------------------
    check("mod_id = universal_key_combo 且与目录名一致",
          mod_id == "universal_key_combo" and mod_id == ROOT.name, f"{mod_id} / dir={ROOT.name}")
    check("mod_name = Universal Key Combo Patch", mod_name == "Universal Key Combo Patch")
    check("mod_group_id = org.ibeet.universalkeycombo", group == "org.ibeet.universalkeycombo")
    check("版本两处一致（gradle.properties / UniversalKeyComboMetadata），且 = 0.1.0",
          gradle_ver == code_ver == "0.1.0", f"{gradle_ver} / {code_ver}")
    check("运行时目标 1.18.2 / Forge 40.3.11",
          props.get("minecraft_version") == "1.18.2" and props.get("forge_version") == "40.3.11")

    # --- build --------------------------------------------------------------
    check("构建名使用 mod_id", "archivesName = mod_id" in build_gradle)
    check("Java 17 工具链", "JavaLanguageVersion.of(17)" in build_gradle)
    check("settings 根项目名", "rootProject.name = 'universal_key_combo'" in settings)
    check("ForgeGradle 6 + official 映射",
          "id 'net.minecraftforge.gradle' version '[6.0,6.2)'" in build_gradle
          and "mappings channel: 'official', version: minecraft_version" in build_gradle)
    check("jar MANIFEST 登记唯一 MixinConfigs",
          "'MixinConfigs': 'universal_key_combo.mixins.json'" in build_gradle)
    check("build.cmd 钉 JDK 17 且默认工程内 Gradle 缓存",
          r'set "JAVA_HOME=C:\Program Files\Java\jdk-17.0.4"' in build_cmd
          and r'GRADLE_USER_HOME=%CD%\.gradle-home' in build_cmd)
    check("没有额外模组依赖（只依赖 Forge + MC）",
          "compileOnly" not in build_gradle
          and "minecraft \"net.minecraftforge:forge:${minecraft_version}-${forge_version}\"" in build_gradle)
    toml_placeholders = set(re.findall(r"\$\{([a-z_]+)\}", toml))
    gradle_placeholders = set(re.findall(r"^\s+([a-z_]+)\s*:", build_gradle, re.M))
    check("toml 占位符都有 build.gradle 替换值",
          toml_placeholders <= gradle_placeholders,
          f"缺={sorted(toml_placeholders - gradle_placeholders)}")

    # --- metadata -----------------------------------------------------------
    check("是 Forge 的 mods.toml（不是 neoforge.mods.toml）",
          (RES / "META-INF" / "mods.toml").exists()
          and not (RES / "META-INF" / "neoforge.mods.toml").exists())
    check("displayTest = IGNORE_ALL_VERSION", 'displayTest="IGNORE_ALL_VERSION"' in toml)
    check("forge / minecraft 依赖都是 CLIENT",
          re.search(r'modId="forge".*?side="CLIENT"', toml, re.S) is not None
          and re.search(r'modId="minecraft".*?side="CLIENT"', toml, re.S) is not None)
    check("不在 toml 里重复登记 mixin（走 MANIFEST）", "[[mixins]]" not in toml)

    # --- mixin config -------------------------------------------------------
    present = {p.stem for p in (SRC / "mixin").rglob("*.java")}
    registered = set(mixins.get("client") or [])
    check("mixin 包名", mixins.get("package") == "org.ibeet.universalkeycombo.mixin")
    check("mixin 目录与注册表一一对应（全 client，无服务端 mixin）",
          registered == present == EXPECTED_MIXINS
          and not mixins.get("mixins") and mixins.get("required") is True,
          f"present={present} registered={registered}")
    check("mixin compatibilityLevel = JAVA_17", mixins.get("compatibilityLevel") == "JAVA_17")
    check("无 refmap、无 @Shadow/@Accessor/@Invoker（ForgeGradle 6 无 mixin AP）",
          "refmap" not in mixins
          and "@Shadow" not in all_java and "@Accessor" not in all_java
          and "@Invoker" not in all_java)

    # --- entry / client-only boundary ---------------------------------------
    check("@Mod 只声明 mod id；入口不引用 client 包或 Dist.CLIENT",
          "@Mod(UniversalKeyCombo.MOD_ID)" in entry
          and "org.ibeet.universalkeycombo.client" not in code_only(entry)
          and "Dist.CLIENT" not in code_only(entry))
    check("代码里没有 NeoForge 包名", "net.neoforged" not in all_java)
    check("没有 Forge TOML 配置（只改原版按键设置）",
          "ForgeConfigSpec" not in all_java and "ModLoadingContext" not in all_java)
    check("没有新增按键动作 / 网络包 / 服务端逻辑",
          all(token not in all_java for token in
              ("new KeyMapping(", "registerKeyBinding", "PacketDistributor", "ServerPlayer", "ServerLevel")))

    # --- pure rules ---------------------------------------------------------
    check("纯规则：标准修饰键 6 个代号、任意键从 32 起、鼠标/未知不可作修饰键",
          "340, 341, 342, 344, 345, 346" in rules
          and "MIN_KEYBOARD_CODE = 32" in rules
          and "isStandardModifierCode" in rules
          and "isUsableCustomModifierCode" in rules)
    check("纯规则：单修饰键选择（排除主键 / 标准键 / 未注册 / 已松开）",
          "selectCustomModifier" in rules
          and "code == mainKeyCode" in rules
          and "stillDown[index]" in rules
          and "registeredCustomModifier[index]" in rules)
    check("纯规则：options.txt 行格式 main:custom 的拆分/构造",
          "buildStoredValue" in rules and "splitStoredValue" in rules
          and "value.indexOf(':', first + 1)" in rules)
    ok, detail = pure_rules_selftest()
    if ok is None:
        print(f"[SKIP] 纯规则自检：{detail}")
        check("纯规则真值表 30/30（跳过：%s）" % detail, True)
    else:
        check("纯规则真值表 30/30（标准键 / 可用性 / 优先级 / 行格式）", ok, detail)

    # --- key tracking / custom modifier storage -----------------------------
    check("按键事件跟踪：keyPress 注入 + 仅 PRESS/RELEASE 更新顺序",
          '"keyPress", "m_90893_"' in keyboard_mixin
          and "KeyComboTracker.onKeyEvent" in keyboard_mixin
          and "InputConstants.PRESS" in tracker and "InputConstants.RELEASE" in tracker
          and "PRESS_ORDER" in tracker)
    check("运行时实际按下状态用 GLFW 轮询（不信任可能过期的顺序表）",
          "InputConstants.isKeyDown" in support
          and "minecraft.getWindow().getWindow()" in support)
    check("自定义修饰键字段与 duck 接口；保存时挂回主键后设置自定义修饰键",
          "@Mixin(KeyMapping.class)" in key_mapping_mixin
          and "implements KeyComboAccess" in key_mapping_mixin
          and "@Unique" in key_mapping_mixin
          and "setKeyModifierAndCode(KeyModifier.NONE, mainKey)" in key_mapping_mixin
          and "interface KeyComboAccess" in access)
    check("KeyMapping 设置新键 / 标准修饰键时清掉自定义修饰键",
          "anyKeyCombo$clearCustomOnModifierSet" in key_mapping_mixin
          and "anyKeyCombo$clearCustomOnKeySet" in key_mapping_mixin
          and '{"setKey", "m_90848_"}' in key_mapping_mixin
          and 'method = "setKeyModifierAndCode"' in key_mapping_mixin)
    check("KeyMapping 显示 / 默认值 / 冲突判断走自定义修饰键",
          "anyKeyCombo$customKeyMessage" in key_mapping_mixin
          and "KeyComboSupport.formatCombo" in key_mapping_mixin
          and "anyKeyCombo$isNotDefault" in key_mapping_mixin
          and "anyKeyCombo$customConflict" in key_mapping_mixin
          and "KeyComboSupport.sameBinding" in key_mapping_mixin
          and '"getTranslatedKeyMessage", "m_90863_"' in key_mapping_mixin
          and '"isDefault", "m_90864_"' in key_mapping_mixin
          and '"same", "m_90850_"' in key_mapping_mixin)
    check("KeyMapping 两个基础构造器都注册到自定义注册表",
          "anyKeyCombo$onConstruct" in key_mapping_mixin
          and "KeyComboRegistry.register" in key_mapping_mixin
          and "KeyMapping(<init>" not in key_mapping_mixin
          and "InputConstants$Type;ILjava/lang/String;)V" in key_mapping_mixin
          and "KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Ljava/lang/String;)V" in key_mapping_mixin)

    # --- Forge interface / lookup ------------------------------------------
    check("Forge 默认方法改为自定义意识（3 个 @Overwrite，remap=false）",
          "@Mixin(IForgeKeyMapping.class)" in forge_mapping_mixin
          and "interface ForgeKeyMappingMixin" in forge_mapping_mixin
          and forge_mapping_mixin.count("@Overwrite") == 3
          and "isConflictContextAndModifierActive" in forge_mapping_mixin
          and "isActiveAndMatches" in forge_mapping_mixin
          and "hasKeyModifierConflict" in forge_mapping_mixin
          and "remap = false" in forge_mapping_mixin)
    check("点击解析：无自定义修改键时原样走 Forge，否则插入自定义优先级",
          "@Mixin(KeyBindingMap.class)" in binding_map_mixin
          and 'method = "lookupActive"' in binding_map_mixin
          and "hasAnyCustomModifier" in binding_map_mixin
          and "KeyComboSupport.resolveActive" in binding_map_mixin
          and "getActiveModifier" in support
          and "findCustom" in support and "findUnmodified" in support)
    check("标准修饰键优先于自定义修改键；主键自身不当修饰键",
          "activeStandard != KeyModifier.NONE" in support
          and "!activeStandard.matches(keyCode)" in support
          and "selectedCustomModifier(keyCode)" in support
          and "code == mainKeyCode" in rules)
    check("按住状态（isDown）通过 Forge 默认方法覆盖走自定义修改键",
          "getCustomModifier(self)" in forge_mapping_mixin
          and "KeyComboSupport.isKeyDown" in forge_mapping_mixin
          and "getKeyConflictContext().isActive()" in forge_mapping_mixin)

    # --- options persistence ------------------------------------------------
    check("Options 持久化注入：load / save 双名（m_92140_ / m_92169_）+ remap=false",
          '"load", "m_92140_"' in options_mixin
          and '"save", "m_92169_"' in options_mixin
          and options_mixin.count("@Inject") == 2
          and "remap = false" in options_mixin
          and "KeyComboOptionsFile.load" in options_mixin
          and "KeyComboOptionsFile.save" in options_mixin)
    check("options.txt key_ 行：标准修饰键跳过，仅处理 main:customKeyName",
          "KeyComboRules.splitStoredValue" in options_file
          and "isStandardModifierToken" in options_file
          and "InputConstants.getKey(parts[1])" in options_file
          and "mapping.getKey().equals(mainKey)" in options_file
          and 'optionName.startsWith("key_")' in options_file)
    check("只在有自定义修改键时回写 options.txt，主键行保持 Forge 格式",
          "customModifier == null" in options_file
          and "changed" in options_file
          and "prefix + mapping.getKey().getName() + \":\" + customModifier.getName()" in options_file)
    check("持久化 helper 不改 Forge 的 key 行解析，仅 load/save 尾部补第二键",
          "processOptions" not in all_java
          and "saveString" not in all_java
          and "Files.readAllLines" in options_file
          and "Files.write" in options_file)

    # --- key binds screen ---------------------------------------------------
    check("按键界面：keyPressed / mouseClicked 双名注入，remap=false",
          "@Mixin(KeyBindsScreen.class)" in screen_mixin
          and '"keyPressed", "m_7933_"' in screen_mixin
          and '"mouseClicked", "m_6375_"' in screen_mixin
          and screen_mixin.count("@Inject") == 2
          and "remap = false" in screen_mixin)
    check("单键保持 Forge 行为；按住第一键再按第二键升级为自定义组合",
          "KeyComboSupport.isUsableCustomModifier(pressed)" in screen_mixin
          and "anyKeyCombo$candidateModifier" in screen_mixin
          and "self.selectedKey = null" in screen_mixin
          and "Util.getMillis()" in screen_mixin
          and "KeyComboSupport.setCustomCombo" in screen_mixin
          and "KeyMapping.resetMapping" in screen_mixin)
    check("标准修饰键 / Escape 走 Forge 原路径；鼠标按钮可作主键",
          "KeyModifier.getActiveModifier() != KeyModifier.NONE" in screen_mixin
          and "KeyModifier.isKeyCodeModifier(pressed)" in screen_mixin
          and "GLFW.GLFW_KEY_ESCAPE" in screen_mixin
          and "InputConstants.Type.MOUSE.getOrCreate(button)" in screen_mixin)
    check("没有新增界面 / 没有配置 GUI（沿用原按键设置界面）",
          not any("Screen" in p.stem and "KeyBindsScreenMixin" not in p.stem
                  for p in SRC.rglob("*.java"))
          and "OptionsScreen" not in all_java)

    # --- language files -----------------------------------------------------
    lang_dir = RES / "assets" / "universal_key_combo" / "lang"
    try:
        en = json.loads((lang_dir / "en_us.json").read_text(encoding="utf-8"))
        zh = json.loads((lang_dir / "zh_cn.json").read_text(encoding="utf-8"))
    except (FileNotFoundError, json.JSONDecodeError):
        en, zh = {}, {}
    check("en_us / zh_cn 组合键显示格式", en == EXPECTED_LANG and zh == EXPECTED_LANG,
          f"en={en} zh={zh}")

    # --- docs / release metadata -------------------------------------------
    docs = ["docs/需求文档.md", "docs/测试规范.md", "docs/当前状态.md", "docs/交接文档.md",
            "docs_release/安装说明.md", "README.md", "release.json",
            "tools/release/make_release.ps1"]
    missing = [p for p in docs if not (ROOT / p).exists()]
    check("项目文档 / README / release 元数据齐全", not missing, ", ".join(missing))

    try:
        release = json.loads(text("release.json"))
    except (FileNotFoundError, json.JSONDecodeError):
        release = {}
    include = release.get("include") or []
    check("release.json 身份/版本/产物名一致",
          release.get("mod_id") == "universal_key_combo"
          and release.get("dir_name") == "universal_key_combo"
          and release.get("version") == "0.1.0"
          and release.get("package_suffix") == "1.18.2"
          and any(isinstance(item, str) and item.endswith("universal_key_combo-0.1.0.jar") for item in include)
          and "docs_release/安装说明.md" in include,
          str(release))

    ps1 = ROOT / "tools" / "release" / "make_release.ps1"
    if ps1.exists():
        data = ps1.read_bytes()
        check("make_release.ps1 带 UTF-8 BOM（PowerShell 5.1 中文兼容）",
              data.startswith(b"\xef\xbb\xbf"))
        check("make_release.ps1 指向本模组版本常量",
              "UniversalKeyComboMetadata" in ps1.read_text(encoding="utf-8", errors="replace")
              and "universal_key_combo" in ps1.read_text(encoding="utf-8", errors="replace"))
    else:
        check("make_release.ps1 存在", False)
        check("make_release.ps1 指向本模组版本常量", False)

    # --- hygiene ------------------------------------------------------------
    check("没有 TODO / 本机路径 / 其他工作区名",
          "TODO" not in all_java
          and "C:\\Users" not in all_java
          and "AAAWorkersSpace" not in all_java)

    # --- jar ----------------------------------------------------------------
    jar_path = ROOT / "build" / "libs" / f"universal_key_combo-{gradle_ver}.jar"
    if not jar_path.exists():
        check(f"jar 已构建：{jar_path.relative_to(ROOT)}（先跑 build.cmd build）", False,
              "未找到产物")
    else:
        with zipfile.ZipFile(jar_path) as zf:
            names = set(zf.namelist())
            jar_toml = zf.read("META-INF/mods.toml").decode("utf-8")
            manifest = zf.read("META-INF/MANIFEST.MF").decode("utf-8")
        expected_entries = EXPECTED_CLASSES | {
            "META-INF/mods.toml",
            "pack.mcmeta",
            "universal_key_combo.mixins.json",
            "assets/universal_key_combo/lang/en_us.json",
            "assets/universal_key_combo/lang/zh_cn.json",
        }
        check("jar 内容齐全（14 个 class + 元数据 + 语言）",
              expected_entries <= names,
              ", ".join(sorted(expected_entries - names)))
        check("jar 内没有内部目录或服务端类",
              not any(n.startswith(("tools/", "docs/", "docs_release/", "backup/", "dist/",
                                    "testconfig/", "probes/", "net/neoforged/")) for n in names))
        manifest_unwrapped = manifest.replace("\r\n ", "").replace("\n ", "")
        check("jar metadata 已展开且 modId/版本/显示名正确",
              "${" not in jar_toml and 'modId="universal_key_combo"' in jar_toml
              and f'version="{gradle_ver}"' in jar_toml
              and 'displayName="Universal Key Combo Patch"' in jar_toml)
        check("jar MANIFEST 带 MixinConfigs = universal_key_combo.mixins.json",
              "MixinConfigs: universal_key_combo.mixins.json" in manifest_unwrapped)
        check("jar 大小合理（> 8,000 B）", jar_path.stat().st_size > 8_000,
              str(jar_path.stat().st_size))

    print()
    print(f"结果：{PASSES} PASS / {len(FAILS)} FAIL（共 {PASSES + len(FAILS)} 项）")
    for fail in FAILS:
        print("  - " + fail)
    return 1 if FAILS else 0


if __name__ == "__main__":
    sys.exit(main())

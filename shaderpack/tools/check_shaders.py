#!/usr/bin/env python3
"""Compiles every mine-shader program with glslangValidator (a strict GLSL compiler, like NVIDIA/AMD/Intel drivers),
under each profile in shaders.properties plus "everything on" and "everything off".

    python3 shaderpack/tools/check_shaders.py [path/to/shaders]

Needs glslangValidator (apt install glslang-tools). Includes are inlined and Iris's macros defined, like Iris does."""
import os
import re
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
SHADERS = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "mine-shader", "shaders")
IRIS_MACROS = """#define MC_VERSION 12101
#define MC_GL_VERSION 320
#define MC_GLSL_VERSION 150
#define IS_IRIS
#define MC_RENDER_STAGE_NONE 0
#define MC_RENDER_STAGE_SKY 1
#define MC_RENDER_STAGE_SUNSET 2
#define MC_RENDER_STAGE_CUSTOM_SKY 3
#define MC_RENDER_STAGE_SUN 4
#define MC_RENDER_STAGE_MOON 5
#define MC_RENDER_STAGE_STARS 6
#define MC_RENDER_STAGE_VOID 7
"""


def inline(path, seen):
    out = []
    for line in open(path, encoding="utf-8"):
        m = re.match(r'\s*#include\s+"(/[^"]+)"', line)
        if m:
            out.append(inline(os.path.join(SHADERS, m.group(1).lstrip("/")), seen))
        else:
            out.append(line)
    return "".join(out)


def apply_options(text, options):
    for name, value in options.items():
        if value is True:
            text = re.sub(r"^//\s*#define " + name + r"\b", "#define " + name, text, flags=re.M)
        elif value is False:
            text = re.sub(r"^#define " + name + r"\b", "//#define " + name, text, flags=re.M)
        else:
            text = re.sub(r"^(#define " + name + r") \S+", r"\g<1> " + value, text, flags=re.M)
            text = re.sub(r"^(const \w+ " + name + r" =) [^;]+;", r"\g<1> " + value + ";", text, flags=re.M)
    return text


def profiles():
    props = open(os.path.join(SHADERS, "shaders.properties"), encoding="utf-8").read()
    out = {}
    for m in re.finditer(r"^profile\.(\w+)\s*=\s*(.*)$", props, re.M):
        opts = {}
        for token in m.group(2).split():
            if token.startswith("!"):
                opts[token[1:]] = False
            elif "=" in token:
                k, v = token.split("=", 1)
                opts[k] = v
            else:
                opts[token] = True
        out[m.group(1)] = opts
    settings = open(os.path.join(SHADERS, "lib", "settings.glsl"), encoding="utf-8").read()
    booleans = re.findall(r"^(?://)?#define (\w+)\s*(?://.*)?$", settings, re.M)
    out["ALL_ON"] = {b: True for b in booleans} | {"WATER_STYLE": "2", "CLOUD_STYLE": "1", "SHADOW_FILTER": "2"}
    out["ALL_ON_WATER0_CLOUDS0"] = out["ALL_ON"] | {"WATER_STYLE": "0", "CLOUD_STYLE": "0", "SHADOW_FILTER": "0"}
    out["ALL_OFF"] = {b: False for b in booleans} | {"CLOUD_STYLE": "2"}
    return out


def main():
    programs = sorted(f for f in os.listdir(SHADERS) if f.endswith((".vsh", ".fsh")))
    failures = 0
    with tempfile.TemporaryDirectory() as tmp:
        for name, opts in profiles().items():
            for program in programs:
                text = inline(os.path.join(SHADERS, program), set())
                text = apply_options(text, opts)
                # Iris: macros right after #version.
                text = re.sub(r"^(#version[^\n]*\n)", lambda m: m.group(1) + IRIS_MACROS, text, count=1)
                stage = "vert" if program.endswith(".vsh") else "frag"
                path = os.path.join(tmp, program.replace(".", "_") + "." + stage)
                open(path, "w").write(text)
                r = subprocess.run(["glslangValidator", path], capture_output=True, text=True)
                if r.returncode != 0:
                    failures += 1
                    errors = [l for l in r.stdout.splitlines() if "ERROR" in l][:4]
                    print(f"FAIL {name:24} {program}: " + " | ".join(errors))
    print("all programs compile" if failures == 0 else f"{failures} failures")
    sys.exit(1 if failures else 0)


if __name__ == "__main__":
    main()

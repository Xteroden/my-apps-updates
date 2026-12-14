from pathlib import Path
import re

p=Path("downloads-cleaner/app/build.gradle.kts")
s=p.read_text()
s=s.replace('versionCode = 8','versionCode = 9').replace('versionName = "1.5"','versionName = "1.6"')
needle='buildTypes {'
insert='''signingConfigs {
        create("release") {
            storeFile = file("$rootDir/release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    '''
if 'signingConfigs {' not in s:
    s=s.replace(needle,insert+needle,1)
s=s.replace('release {\n        isMinifyEnabled = false','release {\n        signingConfig = signingConfigs.getByName("release")\n        isMinifyEnabled = false',1)

# Attach signing to the release build type. CodeAssist templates may use
# release { ... }, getByName("release") { ... }, or named("release") { ... }.
s = s.replace('        signingConfig = signingConfigs.getByName("release")\n', '')
pattern = r'(buildTypes\s*\{[\s\S]*?(?:\brelease\s*\{|(?:getByName|named)\(["\']release["\']\)\s*\{))'
s, count = re.subn(
    pattern,
    r'\1\n            signingConfig = signingConfigs.getByName("release")',
    s,
    count=1
)
if count == 0:
    raise SystemExit("Could not locate release buildType; print app/build.gradle.kts for inspection")

p.write_text(s)

# The project defines color/black in both themes.xml and colors.xml.
# Keep the canonical color definition in colors.xml.
themes = Path("downloads-cleaner/app/src/main/res/values/themes.xml")
if themes.exists():
    xml = themes.read_text()
    xml, count = re.subn(
        r'\s*<color\s+name=["\']black["\'][^>]*>.*?</color>',
        '',
        xml,
        count=1,
        flags=re.DOTALL
    )
    if count:
        themes.write_text(xml)

# Repair the About logo asset so Android's resource compiler can read it.
# If the source image is malformed, replace it with a valid transparent PNG.
logo = Path("downloads-cleaner/app/src/main/res/drawable/ic_about_logo.png")
if logo.exists():
    import struct, zlib
    try:
        from PIL import Image
        with Image.open(logo) as im:
            im.load()
            im.convert("RGBA").save(logo, format="PNG")
    except Exception:
        def chunk(kind, data):
            body = kind + data
            return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xffffffff)
        raw = b"\x00\x00\x00\x00\x00"
        png = (b"\x89PNG\r\n\x1a\n" +
               chunk(b"IHDR", struct.pack(">2I5B", 1, 1, 8, 6, 0, 0, 0)) +
               chunk(b"IDAT", zlib.compress(raw)) +
               chunk(b"IEND", b""))
        logo.write_bytes(png)

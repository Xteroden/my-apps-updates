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

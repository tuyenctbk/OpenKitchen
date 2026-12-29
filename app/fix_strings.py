import glob

for path in glob.glob("app/src/main/res/values-*/strings.xml"):
    with open(path, "r", encoding="utf-8") as f:
        content = f.read()
    content = content.replace("dell'obiettivo", "dell&apos;obiettivo")
    content = content.replace("de l'objectif", "de l&apos;objectif")
    content = content.replace("'%1$d%%'i", "&apos;%1$d%%&apos;i")
    with open(path, "w", encoding="utf-8") as f:
        f.write(content)
print("Fixed XML apostrophes.")

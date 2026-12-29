import glob, re

for path in glob.glob("app/src/main/res/values-*/strings.xml"):
    with open(path, "r", encoding="utf-8") as f:
        text = f.read()
    
    def replace_match(m):
        prefix = m.group(1)
        content = m.group(2)
        fixed = content.replace("&apos;", "'").replace("'", "&apos;")
        return f'{prefix}{fixed}</string>'
    
    pattern = re.compile(r'(<string\s+name="[^"]+">)(.*?)(</string>)', re.DOTALL)
    new_text = pattern.sub(replace_match, text)
    
    with open(path, "w", encoding="utf-8") as f:
        f.write(new_text)

print("Quotes fixed with &apos;.")

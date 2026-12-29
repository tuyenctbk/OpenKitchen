import glob, xml.etree.ElementTree as ET

for path in glob.glob("app/src/main/res/values-*/strings.xml"):
    with open(path, "r", encoding="utf-8") as f:
        text = f.read()
    
    try:
        root = ET.fromstring(text)
    except Exception as e:
        print(f"Error parsing {path}: {e}")
        continue
    
    seen = set()
    new_children = []
    for child in root:
        if child.tag == "string":
            name = child.attrib.get("name")
            if name in seen:
                continue
            seen.add(name)
        new_children.append(child)
    
    full_content = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
    for child in new_children:
        if child.tag == "string":
            name = child.attrib.get("name")
            val = child.text or ""
            full_content += f'    <string name="{name}">{val}</string>\n'
    full_content += '</resources>\n'
    
    with open(path, "w", encoding="utf-8") as f:
        f.write(full_content)

print("Duplicates removed and XML cleaned.")

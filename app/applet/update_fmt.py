import glob

for path in glob.glob("app/src/main/res/values-*/strings.xml") + ["app/src/main/res/values/strings.xml"]:
    with open(path, "r", encoding="utf-8") as f:
        text = f.read()
    
    if "macro_goal_achievement_format" in text:
        lines = text.splitlines()
        new_lines = []
        for line in lines:
            if 'name="macro_goal_achievement_format"' in line:
                indent = line[:line.index("<")]
                new_lines.append(f'{indent}<string name="macro_goal_achievement_format">%1$d%%</string>')
            else:
                new_lines.append(line)
        with open(path, "w", encoding="utf-8") as f:
            f.write("\n".join(new_lines) + "\n")

print("Updated macro_goal_achievement_format to %1$d%%.")

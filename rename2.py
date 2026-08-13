import os
import re

def replace_in_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    new_content = content
    new_content = re.sub(r'\bgetTextSample\b', 'getExample', new_content)
    new_content = re.sub(r'\bsetTextSample\b', 'setExample', new_content)
    new_content = re.sub(r'\bgetText1\b', 'getTexts().isEmpty() ? "" : getTexts().get(0)', new_content)
    new_content = re.sub(r'\bgetText2\b', 'getTexts().size() > 1 ? getTexts().get(1) : null', new_content)

    if new_content != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated: {filepath}")

for root, dirs, files in os.walk('c:\\kaoutar\\springBoot\\exercices\\annotation-platform\\src'):
    for file in files:
        if file.endswith('.java'):
            replace_in_file(os.path.join(root, file))

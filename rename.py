import os
import re

def replace_in_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    new_content = content
    new_content = re.sub(r'\bTextSample\b', 'Example', new_content)
    new_content = re.sub(r'\btextSample\b', 'example', new_content)
    new_content = re.sub(r'\btextSamples\b', 'examples', new_content)
    new_content = re.sub(r'\bTextSamples\b', 'Examples', new_content)
    
    # Also update repository variables like textSampleRepository -> exampleRepository
    new_content = re.sub(r'\btextSampleRepository\b', 'exampleRepository', new_content)

    if new_content != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated: {filepath}")

for root, dirs, files in os.walk('c:\\kaoutar\\springBoot\\exercices\\annotation-platform\\src'):
    for file in files:
        if file.endswith('.java') or file.endswith('.html') or file.endswith('.xml'):
            replace_in_file(os.path.join(root, file))

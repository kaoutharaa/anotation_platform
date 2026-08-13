import os
import re

def replace_in_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    new_content = content
    # Replace method names
    new_content = re.sub(r'findByUserAndTextSample', 'findByUserAndExample', new_content)
    new_content = re.sub(r'existsByUserAndTextSample', 'existsByUserAndExample', new_content)
    new_content = re.sub(r'textSampleId', 'exampleId', new_content)
    new_content = re.sub(r'TextSampleRepository', 'ExampleRepository', new_content)
    new_content = re.sub(r'countTextSamples', 'countExamples', new_content)

    if new_content != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated: {filepath}")

for root, dirs, files in os.walk('c:\\kaoutar\\springBoot\\exercices\\annotation-platform\\src'):
    for file in files:
        if file.endswith('.java'):
            replace_in_file(os.path.join(root, file))

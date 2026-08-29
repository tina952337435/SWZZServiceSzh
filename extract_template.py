import zipfile, re

path = r'D:\work\UploadDoc\MB\FloodReportMonth.docx'
with zipfile.ZipFile(path) as z:
    xml = z.read('word/document.xml').decode('utf-8')

paras = re.findall(r'<w:p[ >].*?</w:p>', xml, re.DOTALL)
lines = []
for p in paras:
    texts = re.findall(r'<w:t[^>]*>(.*?)</w:t>', p, re.DOTALL)
    line = ''.join(texts)
    lines.append(line)

with open(r'D:\work\UploadDoc\MB\_extracted_template.txt', 'w', encoding='utf-8') as f:
    for i, l in enumerate(lines, 1):
        f.write(f'{i}\t{l}\n')

# 占位符统计
placeholders = re.findall(r'\$[^\$\s]+\$', xml)
print('=== 占位符 ===')
for p in sorted(set(placeholders)):
    print(p)
print('=== 总数:', len(set(placeholders)), '===')

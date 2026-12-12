import sys, re, glob, json, collections

def scan(path):
    s = open(path, encoding='utf-8').read()
    i, n = 0, len(s)
    line = 1
    out = []          # (line, body)
    state = 'code'
    while i < n:
        c = s[i]
        if c == '\n':
            line += 1
        if state == 'code':
            if s.startswith('"""', i):
                j = i + 3
                start = line
                buf = []
                while j < n and not s.startswith('"""', j):
                    if s[j] == '\n':
                        line += 1
                    buf.append(s[j])
                    j += 1
                body = ''.join(buf)
                if re.search(r'[\u3000-\u303f\u4e00-\u9fff\uff00-\uffef]', body):
                    out.append((start, body))
                i = j + 3
                continue
            if c == '"':
                j = i + 1
                buf = []
                while j < n:
                    ch = s[j]
                    if ch == '\\':
                        buf.append(s[j:j + 2]); j += 2; continue
                    if ch == '"':
                        break
                    if ch == '\n':
                        break
                    if ch == '$' and j + 1 < n and s[j + 1] == '{':
                        # 模板表达式，跳过配平
                        depth = 0
                        k = j + 1
                        while k < n:
                            if s[k] == '{': depth += 1
                            elif s[k] == '}':
                                depth -= 1
                                if depth == 0: break
                            k += 1
                        buf.append(s[j:k + 1]); j = k + 1; continue
                    buf.append(ch); j += 1
                body = ''.join(buf)
                if re.search(r'[\u3000-\u303f\u4e00-\u9fff\uff00-\uffef]', body):
                    out.append((line, body))
                i = j + 1
                continue
            if s.startswith('//', i):
                j = s.find('\n', i)
                i = n if j < 0 else j
                continue
            if s.startswith('/*', i):
                j = s.find('*/', i + 2)
                if j < 0: break
                line += s.count('\n', i, j)
                i = j + 2
                continue
            if c == "'":
                j = i + 1
                while j < n and s[j] != "'":
                    j += 2 if s[j] == '\\' else 1
                i = j + 1
                continue
        i += 1
    return out

total = 0
items = []
for f in sorted(glob.glob('app/native/app/src/main/java/**/*.kt', recursive=True)):
    for line, body in scan(f):
        total += 1
        items.append({'file': f, 'line': line, 'body': body})
print('剩余含中文的字符串常量:', total, '文件数:', len({x['file'] for x in items}))
uniq = collections.Counter(x['body'] for x in items)
print('唯一:', len(uniq), '总字符:', sum(len(k) for k in uniq))
for f, c in collections.Counter(x['file'] for x in items).most_common(15):
    print(f'  {c:3d}  {f}')
json.dump(items, open('zh_left.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=0)

# -*- coding: utf-8 -*-
"""Combina sursele de intrebari intr-un singur fisier pentru aplicatie si le valideaza.

Surse (folderul surse/):
  original_*.json  - intrebari originale, scrise pentru proiect (sursa principala)
  opentdb_ro.json  - intrebari Open Trivia Database traduse si adaptate (supliment, CC BY-SA 4.0)

Utilizare:  python -I merge_questions.py <folder_surse> <fisier_iesire.json>
Rezultat:   {"version": VERSION, "questions": [{"text", "options"[4], "correctIndex", "genre", "year",
                                         "actor", "difficulty", "source"}, ...]}

Ordinea variantelor se amesteca determinist (dupa textul intrebarii), deci rularea repetata
produce acelasi fisier, iar adaugarea unei intrebari noi nu le schimba pe celelalte.
"""
import collections
import glob
import hashlib
import json
import os
import random
import re
import sys

GENRES = ['Acțiune', 'Comedie', 'Horror', 'SF', 'Dramă']
DECADES = ["'80", "'90", '2000', '2010+']
MIN_PER_CATEGORY = 30      # un quiz are cel mult 30 de intrebari
VERSION = 4                # se mareste la fiecare schimbare a bancii: aplicatia reincarca intrebarile doar cand creste
FIELDS = ('id', 'text', 'correct', 'wrong', 'genre', 'year', 'actor', 'difficulty')
ID_PATTERN = re.compile(r'^[a-z]+-\d{3}$')   # de exemplu act-001; ID-ul nu se mai schimbă după ce apare într-un quiz


def decade(year):
    if 1980 <= year <= 1989:
        return "'80"
    if 1990 <= year <= 1999:
        return "'90"
    if 2000 <= year <= 2009:
        return '2000'
    if year >= 2010:
        return '2010+'
    return None            # filmele dinainte de 1980 apar doar in categoriile pe gen


def norm(s):
    return ' '.join(s.lower().split())


def load(folder):
    items = []
    for path in sorted(glob.glob(os.path.join(folder, 'original_*.json'))):
        items += [(q, 'original', os.path.basename(path)) for q in json.load(open(path, encoding='utf-8'))]
    path = os.path.join(folder, 'opentdb_ro.json')
    if os.path.exists(path):
        items += [(q, 'opentdb', 'opentdb_ro.json') for q in json.load(open(path, encoding='utf-8'))]
    return items


def validate(items):
    errors, seen, ids = [], {}, set()
    for q, source, file in items:
        where = '%s: %s' % (file, q.get('text', '?')[:60])
        missing = [f for f in FIELDS if f not in q]
        if missing:
            errors.append('%s -> lipsesc campurile %s' % (where, missing))
            continue
        options = [q['correct']] + list(q['wrong'])
        if len(q['wrong']) != 3:
            errors.append('%s -> trebuie exact 3 variante gresite' % where)
        if any(not isinstance(o, str) or not o.strip() for o in options):
            errors.append('%s -> variantă goală' % where)
        if len({norm(o) for o in options}) != len(options):
            errors.append('%s -> variante duplicate' % where)
        if q['genre'] not in GENRES:
            errors.append('%s -> gen necunoscut: %s' % (where, q['genre']))
        if not isinstance(q['year'], int) or not 1900 <= q['year'] <= 2030:
            errors.append('%s -> an invalid: %s' % (where, q['year']))
        if q['difficulty'] not in (1, 2, 3):
            errors.append('%s -> dificultate invalida: %s' % (where, q['difficulty']))
        if q['actor'] is not None and not (isinstance(q['actor'], str) and q['actor'].strip()):
            errors.append('%s -> actor invalid' % where)
        if not isinstance(q['id'], str) or not ID_PATTERN.match(q['id']):
            errors.append('%s -> ID invalid: %s' % (where, q['id']))
        elif q['id'] in ids:
            errors.append('%s -> ID duplicat: %s' % (where, q['id']))
        ids.add(q['id'])
        key = norm(q['text'])
        if key in seen:
            errors.append('%s -> intrebare duplicata (vezi %s)' % (where, seen[key]))
        seen[key] = file
    return errors


def build(items):
    out = []
    for q, source, _ in items:
        options = [q['correct']] + list(q['wrong'])
        seed = int(hashlib.sha256(q['text'].encode('utf-8')).hexdigest(), 16)
        random.Random(seed).shuffle(options)
        out.append({
            'text': q['text'],
            'options': options,
            'correctIndex': options.index(q['correct']),
            'genre': q['genre'],
            'year': q['year'],
            'actor': q['actor'],
            'difficulty': q['difficulty'],
            'source': source,
        })
    return out


def report(questions):
    count = collections.Counter()
    for q in questions:
        count[q['genre']] += 1
        if decade(q['year']):
            count[decade(q['year'])] += 1
        if q['actor']:
            count['Actori celebri'] += 1
    rows = [(c, count[c]) for c in GENRES + DECADES + ['Actori celebri']]
    print('Total: %d intrebari (%s)' % (len(questions), ', '.join(
        '%s %d' % (s, n) for s, n in collections.Counter(q['source'] for q in questions).most_common())))
    for name, n in rows:
        print('  %-15s %4d%s' % (name, n, '' if n >= MIN_PER_CATEGORY else '   <-- sub minimul de %d' % MIN_PER_CATEGORY))
    print('  dificultate    ' + ', '.join('%d: %d' % kv for kv in sorted(
        collections.Counter(q['difficulty'] for q in questions).items())))
    print('  correctIndex   ' + ', '.join('%d: %d' % kv for kv in sorted(
        collections.Counter(q['correctIndex'] for q in questions).items())))
    return [name for name, n in rows if n < MIN_PER_CATEGORY]


def main():
    sys.stdout.reconfigure(encoding='utf-8')
    folder, out_path = sys.argv[1], sys.argv[2]
    items = load(folder)
    errors = validate(items)
    if errors:
        print('Erori de validare:')
        print('\n'.join('  ' + e for e in errors))
        raise SystemExit(1)

    questions = build(items)
    too_small = report(questions)
    if too_small:
        raise SystemExit('Categorii cu prea putine intrebari: %s' % ', '.join(too_small))

    # o intrebare pe linie: fisierul ramane usor de citit si de comparat intre versiuni
    body = ',\n'.join('  ' + json.dumps(q, ensure_ascii=False) for q in questions)
    with open(out_path, 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n "version": %d,\n "questions": [\n' % VERSION + body + '\n ]\n}\n')
    print('Scris %s' % out_path)


if __name__ == '__main__':
    main()

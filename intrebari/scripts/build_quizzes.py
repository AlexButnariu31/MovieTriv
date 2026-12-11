# -*- coding: utf-8 -*-
"""Construieste fisierul de quiz-uri al aplicatiei din banca de intrebari si din planul quiz-urilor.

Intrari:
  surse/             - intrebarile, fiecare cu un ID stabil (de exemplu act-001); vezi merge_questions.py
  quizzes_plan.json  - quiz-urile: ID, titlu, descriere, categorii si ID-urile celor 10 intrebari,
                       in ordinea din joc

Utilizare:  python -I build_quizzes.py <folder_surse> <quizzes_plan.json> <fisier_iesire.json>
Rezultat:   {"version": VERSION, "quizzes": [{"id", "title", "description", "categories", "difficulty",
             "questions": [{"text", "options"[4], "correctIndex", "difficulty", "source"}, ...]}, ...]}

Scriptul se opreste cu eroare daca un quiz nu are exact 10 intrebari, daca o intrebare lipseste
din surse sau apare in doua quiz-uri, daca o categorie nu exista ori daca un ID de quiz se repeta.
Variantele se amesteca determinist, ca la merge_questions.py.
"""
import collections
import hashlib
import json
import os
import random
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from merge_questions import load, validate  # noqa: E402

VERSION = 3                # se mareste la fiecare schimbare: aplicatia reincarca quiz-urile doar cand creste
QUESTIONS_PER_QUIZ = 10
MAX_CATEGORIES = 3
# ID-urile categoriilor din aplicatie (model/Category.java). „general” nu apare aici: arata toate quiz-urile.
CATEGORIES = ['action', 'adventure', 'comedy', 'drama', 'horror', 'scifi',
              'actors', 'oscar', 'disney', 'decades']
QUIZ_ID = re.compile(r'^[a-z0-9]+(-[a-z0-9]+)*$')


def check_plan(plan, questions):
    errors, quiz_ids, used = [], set(), {}
    for n, quiz in enumerate(plan, start=1):
        qid = quiz.get('id')
        where = 'quiz-ul nr. %d (%s)' % (n, qid)
        if not isinstance(qid, str) or not QUIZ_ID.match(qid):
            errors.append('%s -> ID invalid' % where)
        elif qid in quiz_ids:
            errors.append('%s -> ID duplicat' % where)
        quiz_ids.add(qid)
        for field in ('title', 'description'):
            if not isinstance(quiz.get(field), str) or not quiz[field].strip():
                errors.append('%s -> lipseste „%s”' % (where, field))
        categories = quiz.get('categories')
        if not isinstance(categories, list) or not 1 <= len(categories) <= MAX_CATEGORIES:
            errors.append('%s -> trebuie intre 1 si %d categorii' % (where, MAX_CATEGORIES))
        else:
            unknown = [c for c in categories if c not in CATEGORIES]
            if unknown:
                errors.append('%s -> categorii necunoscute: %s' % (where, unknown))
            if len(set(categories)) != len(categories):
                errors.append('%s -> categorii repetate' % where)
        ids = quiz.get('questions')
        if not isinstance(ids, list) or len(ids) != QUESTIONS_PER_QUIZ:
            errors.append('%s -> trebuie exact %d intrebari, are %s' % (
                where, QUESTIONS_PER_QUIZ, len(ids) if isinstance(ids, list) else 0))
            continue
        for question_id in ids:
            if question_id not in questions:
                errors.append('%s -> intrebare inexistenta: %s' % (where, question_id))
            elif question_id in used:
                errors.append('%s -> %s apare si in %s' % (where, question_id, used[question_id]))
            used[question_id] = qid
    return errors


def shuffled(question):
    options = [question['correct']] + list(question['wrong'])
    seed = int(hashlib.sha256(question['text'].encode('utf-8')).hexdigest(), 16)
    random.Random(seed).shuffle(options)
    return options


def quiz_difficulty(items):
    """Usor, mediu sau greu dupa media intrebarilor. Banca are mai ales intrebari medii, deci pragurile
    sunt sub 2: media pana la 1,5 inseamna usor, pana la 1,8 mediu, peste 1,8 greu."""
    total = sum(i['difficulty'] for i in items)          # 10 intrebari: media x 10
    return 1 if total <= 15 else 2 if total <= 18 else 3


def build(plan, questions):
    out = []
    for quiz in plan:
        items = []
        for question_id in quiz['questions']:
            q, source = questions[question_id]
            options = shuffled(q)
            items.append({'text': q['text'], 'options': options, 'correctIndex': options.index(q['correct']),
                          'difficulty': q['difficulty'], 'source': source})
        out.append({'id': quiz['id'], 'title': quiz['title'].strip(), 'description': quiz['description'].strip(),
                    'categories': quiz['categories'], 'difficulty': quiz_difficulty(items), 'questions': items})
    return out


def report(quizzes, total_questions):
    used = sum(len(q['questions']) for q in quizzes)
    print('Quiz-uri: %d (%d intrebari folosite din %d)' % (len(quizzes), used, total_questions))
    count = collections.Counter(c for q in quizzes for c in q['categories'])
    for category in CATEGORIES:
        print('  %-10s %3d' % (category, count[category]))
    print('  dificultate    ' + ', '.join('%d: %d' % kv for kv in sorted(
        collections.Counter(q['difficulty'] for q in quizzes).items())))


def write(quizzes, path):
    blocks = []
    for quiz in quizzes:
        head = {k: v for k, v in quiz.items() if k != 'questions'}
        lines = ',\n'.join('    ' + json.dumps(q, ensure_ascii=False) for q in quiz['questions'])
        blocks.append('  ' + json.dumps(head, ensure_ascii=False)[:-1] + ', "questions": [\n' + lines + '\n  ]}')
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n "version": %d,\n "quizzes": [\n' % VERSION + ',\n'.join(blocks) + '\n ]\n}\n')


def main():
    sys.stdout.reconfigure(encoding='utf-8')
    folder, plan_path, out_path = sys.argv[1], sys.argv[2], sys.argv[3]
    items = load(folder)
    errors = validate(items)
    questions = {q['id']: (q, source) for q, source, _ in items if 'id' in q}
    plan = json.load(open(plan_path, encoding='utf-8'))['quizzes']
    errors += check_plan(plan, questions)
    if errors:
        print('Erori:')
        print('\n'.join('  ' + e for e in errors))
        raise SystemExit(1)
    quizzes = build(plan, questions)
    report(quizzes, len(questions))
    write(quizzes, out_path)
    print('Scris %s' % out_path)


if __name__ == '__main__':
    main()

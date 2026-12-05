# -*- coding: utf-8 -*-
"""Descarca toate intrebarile cu variante de raspuns din categoria "Entertainment: Film" a Open Trivia Database.

Licenta datelor: CC BY-SA 4.0 (https://opentdb.com) - vezi README.md pentru atribuire.

Utilizare:  python -I fetch_opentdb.py <folder_raw>
Rezultat:   <folder_raw>/film_multiple.json  (textul original, in engleza, decodat)
"""
import json
import os
import sys
import time
import urllib.parse
import urllib.request

BASE = 'https://opentdb.com/'
USER_AGENT = 'MovieTriviaQuizBuilder/1.0 (student educational project; python-urllib)'
CATEGORY_FILM = 11
DELAY = 6  # API-ul permite o cerere la 5 secunde pentru aceeasi adresa IP


def get(path, **params):
    url = BASE + path + '?' + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={'User-Agent': USER_AGENT})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.loads(resp.read().decode('utf-8'))


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    sys.stdout.reconfigure(encoding='utf-8')

    # tokenul de sesiune garanteaza ca nu primim aceeasi intrebare de doua ori
    token = get('api_token.php', command='request')['token']
    time.sleep(DELAY)

    questions, amount = [], 50
    while True:
        data = get('api.php', amount=amount, category=CATEGORY_FILM, type='multiple', encode='url3986', token=token)
        code = data['response_code']
        if code == 0:
            for r in data['results']:
                dec = urllib.parse.unquote
                questions.append({
                    'difficulty': dec(r['difficulty']),
                    'question': dec(r['question']),
                    'correct_answer': dec(r['correct_answer']),
                    'incorrect_answers': [dec(a) for a in r['incorrect_answers']],
                })
            print('  %d intrebari pana acum' % len(questions))
        elif code == 1 and amount > 1:   # au ramas mai putine decat am cerut
            amount = max(1, amount // 2)
        elif code == 5:                  # prea multe cereri: asteptam mai mult
            time.sleep(DELAY * 2)
        else:                            # 4 = token epuizat (am luat tot), 1 cu amount=1 = nu mai e nimic
            break
        time.sleep(DELAY)

    path = os.path.join(out, 'film_multiple.json')
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(questions, f, ensure_ascii=False, indent=1)
    print('Salvat %d intrebari in %s' % (len(questions), path))


if __name__ == '__main__':
    main()

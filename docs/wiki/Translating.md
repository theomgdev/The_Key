# Translating

The Key is available in English and Turkish. Adding your language helps everyone who speaks it.

## Steps

1. **Claim it.** Open a [Translation issue](https://github.com/theomgdev/The_Key/issues/new?template=translation.yml) so nobody duplicates your work.
2. **Copy the source file.** `app/src/main/res/values/strings.xml` → `app/src/main/res/values-<code>/strings.xml`
   - `<code>` is the ISO 639-1 language code: `de`, `es`, `fr`, `ar`, `pt-rBR` (Brazilian Portuguese), `zh-rTW` …
   - Also copy `app/src/main/assets/t/en.txt` → `app/src/main/assets/t/<code>.txt` (the rewards text). Translate what follows each `=`; `|` separates the items of a list.
3. **Translate the text, not the names.** Change only what is between the tags.
4. **Keep placeholders** exactly as they are: `%1$s`, `%2$d`, `\n`. Escape apostrophes as `\'`.
5. **Plurals:** fill every `<plurals>` category your language needs (`zero`, `one`, `two`, `few`, `many`, `other`).
6. **Skip** entries marked `translatable="false"`.
7. **Quick-add keywords** (today, tomorrow, weekdays, units like minutes/hours) are translatable too; the natural-language parser can only understand your language if they are translated.
8. **Check it on a device** by switching the phone language, or with the debug hook `--es tk_lang <code>` if the code is supported.
9. **Open a pull request** titled `i18n(<code>): add <Language> translation`.

## Style guide

| Do | Don't |
|---|---|
| Second person, short, warm ("You did it") | Formal or corporate tone |
| The informal "you" where your language has one | Commands that sound bossy |
| Keep it kind after a missed day ("Fresh start?") | Guilt or shame ("You failed again") |
| Keep brand names as is: *The Key*, *Key task* may be translated if natural | Translate provider names (OpenAI, Gemini …) |
| Use your language's quotation marks and number format | Force English punctuation |

Partial translations are welcome; missing strings fall back to English. Thank you! 🌍

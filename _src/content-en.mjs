// English content for the website. Strings may contain inline HTML (trusted, authored here).
export default {
  lang: 'en',
  locale: 'en_US',
  other: { lang: 'tr', label: 'TR', name: 'Türkçe' },
  home: {
    title: 'The Key: free, open-source goal & to-do app for Android',
    description: "Turn big dreams into today's one thing. The Key is a free, open-source goal & to-do app for Android inspired by Jim Rohn: S.M.A.R.T. goals, habits, reviews. Under 300 KB.",
  },
  builderPage: {
    title: 'S.M.A.R.T. goal builder: write a goal with a why · The Key',
    description: 'Free S.M.A.R.T. goal builder that runs in your browser. Shape one goal: specific, measurable, achievable, relevant, time-bound, with your why and who you will become. Copy the card.',
    crumb: 'Goal builder',
  },
  privacyPage: {
    title: 'Privacy policy · The Key',
    description: 'The Key collects nothing: no account, no analytics, no ads. Your goals and tasks stay on your phone. Optional AI sends only what you ask for, straight to the provider you choose.',
    crumb: 'Privacy',
    eyebrow: 'Privacy policy',
    h1: 'The Key collects nothing.',
    lead: 'Your goals, tasks and habits stay on your phone. The only time anything leaves your device is when <b>you</b> export a file or <b>you</b> turn on the optional AI features with your own key.',
    updated: 'Last updated: 19 December 2026. Applies to The Key 2.0 and later, from GitHub, Google Play or any other source.',
    sections: [
      ['What we collect', `<p>Nothing. The Key has no accounts or sign-up, no analytics or telemetry, no crash-reporting service, no advertising or tracking SDKs, no third-party libraries in the app, and no servers run by the project.</p>
<p>The maintainer cannot see your tasks, goals, habits, settings or keys, and has no way to.</p>`],
      ['Where your data lives', `<ul>
<li>Tasks, goals, habits, reviews and settings are stored as JSON in the app’s private storage on your device, with rotating local backups.</li>
<li><b>Export</b> writes a file to a place you choose. What happens to that file afterwards is up to you and the service you put it in. <b>Import</b> reads a file you choose.</li>
<li>Uninstalling the app or clearing its data deletes everything, including any AI keys.</li>
<li>Android’s own device backup may include app data (never your AI keys), depending on your phone’s settings. That is handled by your device and your Google or manufacturer account, not by The Key.</li>
</ul>`],
      ['Permissions', `<table>
<thead><tr><th scope="col">Permission</th><th scope="col">Why</th><th scope="col">When</th></tr></thead>
<tbody>
<tr><td>Notifications (Android 13+)</td><td>Reminders and the evening “plan tomorrow” nudge</td><td>Asked only when you turn reminders on</td></tr>
<tr><td>Run at startup</td><td>Re-schedule your reminders after a reboot, a time change or an update</td><td>Automatically, no data involved</td></tr>
<tr><td>Vibrate</td><td>Two short pulses when a focus timer ends</td><td>Only during a focus session</td></tr>
<tr><td>Internet</td><td>Only for the AI provider you configure</td><td>Only when AI is on and you start an AI action</td></tr>
</tbody></table>
<p>The Key does not use your location, contacts, camera, microphone, photos, files (except a file you pick for export or import), accounts or advertising ID.</p>`],
      ['Optional AI features', `<p>AI is <b>off by default</b>. If you turn it on:</p>
<ul>
<li><b>You choose the provider</b>: OpenAI, Anthropic, Google, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, a local Ollama or LM Studio server, or any OpenAI-compatible address.</li>
<li><b>Your API key is stored only on your device.</b> It is never included in exports, never logged and never sent anywhere except to that provider.</li>
<li><b>Requests go directly from your phone to the provider.</b> There is no proxy and no server in between.</li>
<li><b>Only what the action needs is sent.</b> “Make this task S.M.A.R.T.” sends that task; “sort my tasks by …” sends the tasks being sorted; chat sends your message and the tasks needed to answer it. Your full database is not uploaded. <i>Share less with AI</i> in the settings limits this to titles.</li>
<li><b>Encryption in transit.</b> The built-in cloud providers are reached over HTTPS. A plain <code>http://</code> address that you type yourself, such as a local server on your own network, is not encrypted.</li>
<li><b>The AI cannot change anything by itself.</b> Changes proposed in the chat are applied only if you approve them; one-tap helpers apply when you tap them and offer Undo.</li>
<li><b>What the provider does with the data</b> is governed by their privacy policy and your agreement with them. If you want nothing to leave your network, use a local model.</li>
</ul>`],
      ['Where you got the app', `<ul>
<li><b>GitHub Releases or Obtainium:</b> GitHub counts downloads and keeps standard server logs under GitHub’s privacy statement.</li>
<li><b>Google Play:</b> Google handles the install and updates under Google’s privacy policy. If you allowed it on your phone, Android also sends crash and “app not responding” diagnostics to Google; the maintainer then sees only aggregated statistics and stack traces, never your tasks or goals. The app contains no Google or Firebase library.</li>
<li><b>This website</b> sets no cookies and loads nothing from other servers. Only your theme choice is saved, in your own browser. GitHub Pages, which hosts it, may keep standard server logs.</li>
</ul>`],
      ['Children', '<p>The Key is a general-audience productivity tool. It collects no data from anyone, including children.</p>'],
      ['Changes and contact', `<p>Changes to this policy are made in public, in <a href="https://github.com/theomgdev/The_Key/blob/master/PRIVACY.md">PRIVACY.md</a>, and listed in the <a href="https://github.com/theomgdev/The_Key/blob/master/CHANGELOG.md">changelog</a>.</p>
<p>Questions: open a thread in <a href="https://github.com/theomgdev/The_Key/discussions/categories/q-a">Discussions → Q&amp;A</a>. Security or privacy problems: report them privately as described in <a href="https://github.com/theomgdev/The_Key/blob/master/SECURITY.md">SECURITY.md</a>.</p>`],
    ],
  },
  ui: {
    skip: 'Skip to content',
    nav: [['#method', 'Method'], ['#science', 'Science'], ['#features', 'Features'], ['#ai', 'AI'], ['#builder', 'Goal builder'], ['#faq', 'FAQ']],
    navLabel: 'Main',
    theme: 'Switch light or dark theme',
    download: 'Download',
    home: 'Home',
    langSwitch: 'Bu sayfayı Türkçe oku',
  },
  hero: {
    eyebrow: 'Version 2.0 · Android goal & to-do app',
    h1: 'Unlock the life <span class="se">you’re aiming for.</span>',
    lead: 'The Key turns a ten-year dream into the one thing worth doing today. A calm goal and to-do app built on Jim Rohn’s goal-setting method and on what behavioural science knows about actually following through.',
    cta: 'Download the APK',
    cta2: 'View the source',
    note: 'Free & open source · under 300 KB · Android 4.0–16',
    obtainium: 'Tip: add the repo to <a href="https://github.com/ImranR98/Obtainium">Obtainium</a> to get updates on their own.',
    phoneLabel: 'Illustration of the Today screen: the Key task “Outline chapter 3”, a short focus list, a habit streak and the quick-add bar.',
  },
  strip: ['No account', 'No ads', 'No trackers', 'Works offline', 'English & Türkçe'],
  method: {
    eyebrow: '01 · The method',
    h2: 'A plan that starts with <span class="se">who you want to be.</span>',
    lead: 'Jim Rohn taught a simple order for setting goals. The Key walks you through it, gently, one door at a time. Skip anything; come back when you’re ready.',
    steps: [
      ['Evaluate & reflect', 'Look honestly at where you stand today: health, money, work, people, growth. No judgement, just a starting point.'],
      ['Dream on four horizons', 'Write freely what you want in <b>1, 3, 5 and 10 years</b>. Big and small, things to have, to do and to learn.'],
      ['Find your why', 'Reasons come first. A strong why carries you on the days when motivation doesn’t show up.'],
      ['Decide who you’ll become', 'Every goal asks you to grow. Name the person you’ll turn into on the way. That part lasts.'],
      ['Make it S.M.A.R.T.', 'Specific, measurable, achievable, relevant, time-bound. A wish becomes something you can start.'],
      ['Plan tomorrow tonight', 'Close the day by choosing tomorrow’s one Key task. Wake up knowing where to begin.'],
      ['Stay accountable', 'Measurable progress you can see, and one tap to share it with the partner who keeps you honest.'],
      ['Review & refine', 'A short weekly review: what moved, what stuck, what to drop. Plans change; direction stays.'],
    ],
    disclaimer: 'The Key is an independent project, not affiliated with Jim Rohn or his estate.',
  },
  science: {
    eyebrow: '02 · The science',
    h2: 'Small nudges, <span class="se">backed by research.</span>',
    lead: 'Each idea below is a well-studied effect. Here is how The Key quietly puts it to work.',
    label: 'In The Key',
    cards: [
      ['Implementation intentions', 'Gollwitzer, 1999', '“If it’s 7 am, then I run” beats “I’ll run more”. Deciding when and where can sharply raise follow-through.', 'Give a step a time and a place. The reminder arrives at that moment, not someday.'],
      ['Mental contrasting (WOOP)', 'Oettingen, 2014', 'Dreaming alone can drain energy. Pairing the wish with the real obstacle, then a plan, makes action likelier.', 'Goals hold the wish, the obstacle you expect and your if-then plan, side by side.'],
      ['Goal-gradient effect', 'Hull, 1932 · Kivetz, 2006', 'We speed up as the finish line gets closer.', 'Measurable progress bars and a “most progress” sort put the near wins in front of you.'],
      ['Fresh-start effect', 'Dai, Milkman & Riis, 2014', 'New weeks, months and years feel like a clean page and spark new effort.', 'The weekly review arrives with the new week, a natural moment to begin again.'],
      ['The progress principle', 'Amabile & Kramer, 2011', 'Of all the things that lift a workday, seeing progress in meaningful work matters most.', 'Finished steps count up toward the goal they serve, so small work feels like it matters.'],
      ['Zeigarnik effect & plans', 'Masicampo & Baumeister, 2011', 'Unfinished tasks keep nagging, but writing a concrete plan for them quiets the noise.', 'Quick add catches the thought in seconds; planning tomorrow tonight lets your mind rest.'],
      ['Small steps', 'Habit research', 'Big goals stall at the first move. A step you can start in two minutes gets started.', 'Break any goal into steps (by hand or with AI) and sort by “quickest first” on low-energy days.'],
      ['Never miss twice', 'Lally et al., 2010', 'Missing a single day barely slows a forming habit. The rule of thumb that follows: don’t miss twice.', 'Forgiving streaks: one miss keeps your streak alive and simply asks you to show up tomorrow.'],
    ],
  },
  features: {
    eyebrow: '03 · Inside the app',
    h2: 'Calm on day one. <span class="se">Deep when you want it.</span>',
    lead: 'Start with a simple list. Grow into goals, habits and reviews at your own pace. Illustrations below are drawn for this page, not screenshots.',
    shots: [
      ['today', 'Today', 'One Key task, a short focus list, your habits, and a quick-add bar that understands “tomorrow 6 pm”.'],
      ['goals', 'Goals', 'Why, who you’re becoming, S.M.A.R.T. checks and measurable progress, sorted by 1–10 year horizon.'],
      ['matrix', 'Views', 'Smart priority, by day, Eisenhower matrix, by goal and by area, plus sorts like quickest first: same tasks, new angle.'],
      ['chat', 'Ask AI', 'Chat to add, edit or finish tasks. Every change the chat proposes waits for your OK.'],
    ],
    listTitle: 'Everything in the box',
    list: [
      'Today view with “the Key task”', 'Natural-language quick add (EN/TR)', 'Goals with why, who-I-become & S.M.A.R.T.',
      'Measurable progress & steps', 'Habits with forgiving streaks', 'Smart priority & Eisenhower matrix',
      'Smart, by day, matrix, by goal and by area views', 'Compass: turn-ons, turn-offs, rules to myself',
      'Weekly review', 'Focus timer', 'Optional fading tasks', 'Reminders & home-screen widget', 'Dark and light themes', 'Optional AI with your own key',
    ],
  },
  phones: {
    today: {
      day: 'Thursday', title: 'Today', keyLabel: 'The Key task', key: 'Outline chapter 3', keyTag: 'Write my book · 5 y',
      focus: 'Focus', items: [['Plan tomorrow tonight', true], ['Call Dad about Sunday', false], ['20-minute run', false]],
      goalLabel: 'Half marathon · 1 y', habit: 'Morning pages', streak: '12 days', add: 'call mom tomorrow 6pm #family', chips: ['Tomorrow 18:00', 'Family'],
    },
    goals: {
      title: 'Goals', tabs: ['1 y', '3 y', '5 y', '10 y'], goal: 'Run a half marathon', why: 'Why', whyText: 'Feel strong and light at forty.',
      become: 'Becoming', becomeText: 'Someone who keeps promises to myself.', progress: '13 of 21 km',
      steps: [['Run 5 km without stopping', true], ['Sign up for the spring race', false], ['Long run every Sunday', false]],
    },
    matrix: {
      title: 'Eisenhower', q: [['Do now', 'Tax form', 'Reply to the landlord'], ['Schedule', 'Book the course', 'Plan the trip'], ['Delegate', 'Fix the sink'], ['Drop', 'Doomscrolling', 'Reorganise apps']],
    },
    chat: {
      title: 'Ask AI', via: 'Claude · your key', user: 'Sort my list by highest return.',
      ai: 'Here’s an order by likely return:', order: ['Finish the portfolio', 'Email 3 past clients', 'Tidy the desk'],
      user2: 'What should I do now?', ai2: 'Outline chapter 3. It’s your Key task, and you have a free hour.',
      apply: 'Done', keep: 'Back to Smart', foot: 'Sorting only changes the view. Chat edits wait for your OK',
    },
  },
  ai: {
    eyebrow: '04 · Optional AI',
    h2: 'Bring your own key. <span class="se">Keep your own data.</span>',
    lead: 'AI is off until you add a key. Then it can help where thinking is hard: shaping goals, splitting them up, and choosing what comes next.',
    can: [
      'Make a task S.M.A.R.T.', 'Break a goal into steps', 'Prioritise your list', 'Sort by anything in plain words: “most prestige first”, “highest return”',
      'Group tasks into areas', 'Chat to add, edit or complete tasks, with your approval first', 'Talk through your week in chat', 'Answer “what should I do now?”',
    ],
    providersTitle: 'Works with',
    providers: ['OpenAI', 'Anthropic Claude', 'Google Gemini', 'OpenRouter', 'Groq', 'Mistral', 'DeepSeek', 'xAI', 'Together', 'Perplexity', 'Ollama (local)', 'LM Studio (local)', 'Any OpenAI-compatible URL'],
    flow: { phone: 'Your phone', phoneSub: 'key stored on device', provider: 'Provider you chose', providerSub: 'direct HTTPS request', us: 'Our servers', usSub: 'there are none' },
    note: 'Your key never leaves your phone except to reach the provider you picked. Run a local model with Ollama or LM Studio and nothing leaves your network at all.',
  },
  tiny: {
    eyebrow: '05 · Tiny & universal',
    h2: 'Smaller than a photo. <span class="se">Runs on almost anything.</span>',
    lead: 'Version 2.0 was rebuilt with zero third-party libraries. It installs in a blink, starts instantly and leaves your storage alone.',
    old: 'Version 1', oldSize: '3.2 MB', now: 'Version 2.0', nowSize: 'under 300 KB', barsLabel: 'App size',
    rangeTitle: 'Android 4.0 to Android 16', rangeSub: 'minSdk 14 · targetSdk 36, from 2011 phones to this year’s flagships.',
    stats: [['0', 'third-party libraries'], ['100%', 'works offline'], ['2', 'languages: English, Türkçe'], ['0', 'accounts needed']],
  },
  privacy: {
    eyebrow: '06 · Privacy',
    h2: 'Your goals are <span class="se">yours alone.</span>',
    items: [
      ['Stays on your device', 'Tasks, goals and notes are stored on your phone. No sign-up, no cloud copy.'],
      ['Nothing is watching', 'No ads, no analytics, no tracking SDKs. There aren’t any libraries to hide them in.'],
      ['Open to inspection', 'Every line of code is public. Read it, build it yourself, or ask someone you trust to check.'],
      ['This website, too', 'No cookies, no fonts or scripts from other servers. Only your theme choice is saved, in your own browser. GitHub, which hosts the page, may keep standard server logs.'],
    ],
  },
  builder: {
    eyebrow: '07 · Try it now',
    h2: 'Build one goal <span class="se">right here.</span>',
    lead: 'A small taste of the app. Shape a goal, add your why, and copy the card. Everything runs in your browser; nothing is sent or saved.',
    more: 'Open the full-page goal builder',
  },
  gb: {
    legend1: 'The goal', legend2: 'Make it S.M.A.R.T.', legend3: 'Your reasons',
    goal: 'What do you want?', goalPh: 'Run a half marathon',
    horizon: 'Horizon', horizons: [['1', '1 year'], ['3', '3 years'], ['5', '5 years'], ['10', '10 years']],
    s: 'Specific', sHint: 'What exactly? Where, with whom?', sPh: 'Finish the city half marathon in April',
    m: 'Measurable', mHint: 'How will you know you’re done?', mPh: '21.1 km, under 2 h 15 min',
    a: 'Achievable', aHint: 'What’s the first step you can take this week?', aPh: 'Three easy 5 km runs this week',
    r: 'Relevant', rHint: 'How does it fit your bigger life?', rPh: 'Part of getting healthy for my family',
    t: 'Time-bound', tHint: 'By when?',
    why: 'Why does it matter?', whyPh: 'I want to feel strong and light at forty.',
    become: 'Who will you become?', becomePh: 'Someone who keeps promises to myself.',
    copy: 'Copy goal', copied: 'Copied. Paste it anywhere.', copyFail: 'Select the text and copy it by hand.', reset: 'Start over',
    score: '{n} of 8 parts filled', days: '{n} days left', day: '1 day left', today: 'Due today', past: 'That date has passed',
    tWhy: 'Why', tBecome: 'Who I’ll become', tBy: 'By', tMade: 'Made with The Key goal builder',
    cardLabel: 'Your goal card', empty: 'Your goal appears here',
  },
  builderExtra: {
    h1: 'S.M.A.R.T. goal builder',
    lead: 'Turn a wish into a goal you can start this week. Fill in what you can; the card updates as you type. It runs fully in your browser: nothing is sent, nothing is saved.',
    tipsTitle: 'How to write a goal that sticks',
    tips: [
      ['Start with the why', 'Reasons make the hard days possible. If the why is thin, the goal will be too.'],
      ['Make it specific', '“Get fit” is a mood. “Run the city half marathon in April” is a plan.'],
      ['Pick a number', 'A measure tells you when you’re done and how far you’ve come.'],
      ['Find the first step', 'If you can’t start it this week, break it down until you can.'],
      ['Tie it to your life', 'A relevant goal pulls in the same direction as your other plans.'],
      ['Set a date', 'A deadline turns “someday” into a calendar you can plan backwards from.'],
      ['Name who you’ll become', 'The person you grow into is the reward that stays after the finish line.'],
    ],
    cta: 'Track it in The Key',
    ctaLead: 'Goals, steps, progress and reviews, in a free app smaller than a photo.',
  },
  faq: {
    eyebrow: '08 · Questions',
    h2: 'Frequently asked',
    items: [
      ['Is The Key really free?', 'Yes. It’s free and open source, with no ads, no in-app purchases, no subscription and no tracking. If it helps you, a star on GitHub or a kind word in Discussions is plenty.'],
      ['How do I install it?', 'Download the APK from the <a href="https://github.com/theomgdev/The_Key/releases/latest">latest release</a> and open it on your phone. Android may ask you to allow installs from your browser or file manager once. To get new versions on their own, add the repository to <a href="https://github.com/ImranR98/Obtainium">Obtainium</a>.'],
      ['Which phones does it run on?', 'Anything from Android 4.0 (Ice Cream Sandwich, 2011) to Android 16. The app is under 300 KB, so it’s also at home on old or low-storage phones.'],
      ['Do I need an account or internet?', 'No. The Key works fully offline and keeps your data on your device. The internet is only used if you turn on AI with your own key.'],
      ['Does the AI cost money?', 'The Key doesn’t charge anything. If you use a cloud provider, you use your own key and that provider’s pricing; many have free tiers. Local models through Ollama or LM Studio are free.'],
      ['Where does my API key go?', 'It’s stored on your phone and sent only to the provider you chose, directly. There’s no server of ours in between, because there’s no server of ours at all.'],
      ['Which languages are supported?', 'English and Turkish, including natural-language quick add in both. More translations are welcome. See how to help below.'],
      ['How can I help?', 'Report bugs, suggest ideas, translate, or send code. Everything happens in the open on GitHub.'],
    ],
  },
  community: {
    eyebrow: '09 · Community',
    h2: 'Built in the open. <span class="se">Come build with us.</span>',
    lead: 'The Key is shaped by the people who use it. Every idea, bug report and translation makes the next door easier to open.',
    cards: [
      ['https://github.com/theomgdev/The_Key', 'Source code', 'Read, fork, build. Stars help others find it.'],
      ['https://github.com/theomgdev/The_Key/discussions', 'Discussions', 'Ideas, questions, show how you plan.'],
      ['https://github.com/theomgdev/The_Key/issues', 'Issues', 'Found a bug? Tell us what happened.'],
      ['https://github.com/theomgdev/The_Key/wiki', 'Wiki', 'Guides, the method in depth, tips.'],
    ],
  },
  final: { h2: 'Your next door is <span class="se">one step away.</span>', lead: 'Free, tiny, private. Install in under a minute.' },
  footer: {
    tagline: 'Unlock the life you’re aiming for.',
    cols: [
      ['App', [['https://github.com/theomgdev/The_Key/releases/latest', 'Download APK'], ['https://github.com/theomgdev/The_Key', 'Source code'], ['https://github.com/theomgdev/The_Key/releases', 'Release notes'], ['@builder', 'Goal builder'], ['@privacy', 'Privacy policy']]],
      ['Community', [['https://github.com/theomgdev/The_Key/discussions', 'Discussions'], ['https://github.com/theomgdev/The_Key/wiki', 'Wiki'], ['https://github.com/theomgdev/The_Key/issues', 'Report a bug']]],
    ],
    small: 'Independent open-source project. Not affiliated with Jim Rohn or his estate. Android is a trademark of Google LLC.',
    made: 'Made by <a href="https://theomgdev.github.io/">Cahit Karahan</a> · <a href="https://theomgdev.github.io/projects/the-key/">How I rebuilt The Key</a>',
  },
  notFound: { title: 'Page not found · The Key', h1: 'This door is locked.', lead: 'The page you’re looking for isn’t here. It may have moved.', back: 'Back to the home page' },
};

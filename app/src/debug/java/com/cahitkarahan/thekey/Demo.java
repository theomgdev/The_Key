package com.cahitkarahan.thekey;

import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;

import java.util.Locale;

/** Debug builds only: fills the store with a believable week, for screenshots and manual testing. */
public final class Demo {
    private Demo() {}

    private static boolean tr;

    private static String t(String en, String trs) { return tr ? trs : en; }

    public static void seed(Store st) {
        tr = "tr".equals(Locale.getDefault().getLanguage());
        st.items.clear();
        long today = Dates.today(), now = Dates.now();

        Item run = goal(st, t("Run a half marathon", "Yarı maraton koş"), "health", Item.H_1Y,
                t("To feel strong at 40 and keep up with my kids", "40 yaşında güçlü hissetmek ve çocuklarıma yetişmek için"),
                t("I am someone who shows up, rain or shine", "Ben yağmur çamur demeden gelen biriyim"));
        run.target = 21; run.current = 12; run.unit = "km";
        run.obstacle = t("Skipping runs when work gets busy", "İş yoğunlaşınca koşuyu atlamak");
        run.ifThen = t("If work runs late, I run 20 minutes before dinner", "İş uzarsa akşam yemeğinden önce 20 dakika koşarım");
        Item book = goal(st, t("Write and publish my first book", "İlk kitabımı yazıp yayımla"), "growth", Item.H_3Y,
                t("I have a story worth telling, and I want my name on a spine", "Anlatmaya değer bir hikâyem var, adımı bir kitap sırtında görmek istiyorum"),
                t("A writer who writes every day", "Her gün yazan bir yazar"));
        book.target = 60000; book.current = 14200; book.unit = t("words", "kelime");
        Item money = goal(st, t("Six months of savings", "Altı aylık birikim"), "wealth", Item.H_1Y,
                t("Freedom to say no to things that don't fit", "Bana uymayan şeylere hayır diyebilme özgürlüğü"), "");
        money.target = 6; money.current = 2; money.unit = t("months", "ay");
        Item spanish = goal(st, t("Hold a conversation in Spanish", "İspanyolca sohbet edebil"), "skills", Item.H_MONTH,
                t("Our trip to Seville in spring", "Baharda Sevilla gezimiz için"), "");
        goal(st, t("Build a cabin by the lake", "Göl kenarına bir kulübe yap"), "things", Item.H_10Y,
                t("A quiet place for the whole family", "Bütün aile için sakin bir yer"), "");

        Item k = task(st, t("Draft chapter 4 opening scene", "4. bölümün açılış sahnesini yaz"), book, today, 60, 5);
        k.key = true;
        task(st, t("Book physio check for knee", "Diz için fizyoterapi randevusu al"), run, today, 10, 4);
        Item call = task(st, t("Call Mom about Sunday lunch", "Pazar yemeği için annemi ara"), null, today, 15, 3);
        call.area = "people"; call.dueTime = true; call.due = Dates.atTime(today, 18, 30);
        task(st, t("Move 10% of salary to savings", "Maaşın %10'unu birikime aktar"), money, today, 5, 4);
        task(st, t("Reply to Deniz's proposal", "Deniz'in teklifine cevap ver"), null, today, 20, 3).area = "work";
        Item over = task(st, t("Renew passport", "Pasaportu yenile"), null, Dates.addDays(today, -3), 30, 4);
        over.postponed = 3; over.area = "things";
        task(st, t("Outline chapter 5", "5. bölümün taslağını çıkar"), book, Dates.addDays(today, 1), 45, 3);
        task(st, t("Find a Spanish conversation partner", "İspanyolca konuşma partneri bul"), spanish, Dates.addDays(today, 2), 30, 3);
        task(st, t("Compare three index funds", "Üç endeks fonunu karşılaştır"), money, 0, 90, 3).energy = 3;
        task(st, t("Buy new running shoes", "Yeni koşu ayakkabısı al"), run, 0, 40, 2);
        task(st, t("Clean up the photo backup", "Fotoğraf yedeğini düzenle"), null, 0, 120, 1).area = "things";
        task(st, t("Send thank-you note to Aylin", "Aylin'e teşekkür notu gönder"), null, 0, 5, 3).area = "people";

        habit(st, t("Run 5 km", "5 km koş"), run, "w:1,3,6", 9, 14);
        habit(st, t("Write 500 words", "500 kelime yaz"), book, "d", 23, 31);
        habit(st, t("Read 20 pages", "20 sayfa oku"), null, "d", 5, 12).area = "growth";
        Item duo = habit(st, t("Spanish: 15 minutes", "İspanyolca: 15 dakika"), spanish, "wd", 4, 6);
        duo.lastDone = now;

        String[][] notes = {
            {"turnons", t("Morning light and a long walk", "Sabah ışığı ve uzun bir yürüyüş")},
            {"turnons", t("Finishing a hard thing before noon", "Zor bir işi öğleden önce bitirmek")},
            {"turnoffs", t("Scrolling before bed", "Yatmadan önce telefonda gezinmek")},
            {"rules", t("Never miss twice", "İki kez üst üste kaçırma")},
            {"rules", t("Plan tomorrow tonight", "Yarını bu akşam planla")},
            {"rules", t("Don't wish it were easier, wish you were better", "Daha kolay olmasını dileme, daha iyi olmayı dile")},
        };
        for (String[] n : notes) {
            Item it = new Item();
            it.kind = Item.NOTE;
            it.list = n[0];
            it.title = n[1];
            st.add(it);
        }
        // a past week of done tasks for the review page
        for (int d = 1; d <= 6; d++) {
            for (int j = 0; j < (d % 3) + 1; j++) {
                Item it = new Item();
                it.kind = Item.TASK;
                it.title = t("Finished task", "Biten görev") + " " + d + "." + j;
                it.status = Item.DONE;
                it.created = Dates.addDays(today, -d - 2);
                it.completed = Dates.addDays(today, -d) + Dates.HOUR * 10;
                it.minutes = 30;
                st.add(it);
                it.created = Dates.addDays(today, -d - 2);
            }
        }
        st.changed();
    }

    private static Item goal(Store st, String title, String area, int horizon, String why, String who) {
        Item g = new Item();
        g.kind = Item.GOAL; g.title = title; g.area = area; g.horizon = horizon; g.why = why; g.who = who;
        g.importance = 4;
        return st.add(g);
    }

    private static Item task(Store st, String title, Item goal, long due, int minutes, int importance) {
        Item i = new Item();
        i.kind = Item.TASK; i.title = title; i.due = due; i.minutes = minutes; i.importance = importance;
        if (goal != null) { i.parent = goal.id; i.area = goal.area; }
        return st.add(i);
    }

    private static Item habit(Store st, String title, Item goal, String rule, int streak, int best) {
        Item i = new Item();
        i.kind = Item.HABIT; i.title = title; i.repeat = rule; i.streak = streak; i.best = best;
        i.lastDone = Dates.addDays(Dates.today(), -1) + Dates.HOUR * 8;
        if (goal != null) { i.parent = goal.id; i.area = goal.area; }
        i.created = Dates.addDays(Dates.today(), -40);
        st.add(i);
        i.created = Dates.addDays(Dates.today(), -40);
        return i;
    }

}

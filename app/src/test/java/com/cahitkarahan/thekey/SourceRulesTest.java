package com.cahitkarahan.thekey;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** Checks on the source itself for bugs the compiler accepts but that crash at once on a device. */
public class SourceRulesTest {
    private static File sources() {
        for (String p : new String[]{"src/main/java", "app/src/main/java"}) {
            File f = new File(p);
            if (f.isDirectory()) return f;
        }
        String repo = System.getProperty("thekey.repo");
        return repo == null ? null : new File(repo, "app/src/main/java");
    }

    /**
     * Inside an anonymous Runnable a bare run() calls the Runnable itself, not the screen's own run():
     * the Focus play button did this and every tap ended in a StackOverflowError.
     */
    @Test public void noRunnableCallsItsOwnRun() throws Exception {
        File root = sources();
        if (root == null) return; // not run from the project folder
        Pattern p = Pattern.compile("void run\\(\\)\\s*\\{[^{}]*(?<![.\\w])run\\(\\);");
        StringBuilder bad = new StringBuilder();
        int files = scan(root, p, bad);
        assertTrue("no sources found", files > 0);
        if (bad.length() > 0) fail("Runnable calls itself:" + bad);
    }

    private static int scan(File dir, Pattern p, StringBuilder bad) throws Exception {
        int n = 0;
        File[] list = dir.listFiles();
        if (list == null) return 0;
        for (File f : list) {
            if (f.isDirectory()) n += scan(f, p, bad);
            else if (f.getName().endsWith(".java")) {
                n++;
                Matcher m = p.matcher(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
                while (m.find()) bad.append("\n  ").append(f.getName()).append(": ").append(m.group().replaceAll("\\s+", " "));
            }
        }
        return n;
    }
}

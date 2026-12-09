package library;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Draws the command line screens: navy background, a centered box, teal headings.
 * It only draws and reads text. All the library logic is in Main and the other classes.
 */
public class Screen {

    // ---------- Colours (24-bit ANSI) ----------
    private static final String ESC = "\u001B[";

    private static String bg(int r, int g, int b) { return ESC + "48;2;" + r + ";" + g + ";" + b + "m"; }
    private static String fg(int r, int g, int b) { return ESC + "38;2;" + r + ";" + g + ";" + b + "m"; }

    public static final String SCREEN_BG = bg(13, 20, 38);    // dark navy (whole screen)
    public static final String BOX_BG = bg(27, 40, 69);       // lighter navy (the box)
    private static final String BORDER_BG = bg(20, 150, 138);   // teal frame (drawn with colour, not symbols)
    public static final String TEAL = fg(45, 212, 191);
    public static final String WHITE = fg(236, 242, 250);
    public static final String MUTED = fg(139, 156, 184);
    public static final String GREEN = fg(74, 222, 128);
    public static final String RED = fg(255, 120, 120);
    public static final String YELLOW = fg(250, 204, 21);
    public static final String BLUE = fg(96, 165, 250);
    private static final String BOLD = ESC + "1m";
    private static final String NORMAL = ESC + "22m";

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*[A-Za-z]");

    private static final int MAX_BOX = 104;   // widest box
    private static final int MIN_WIDTH = 64;  // narrowest terminal we plan for

    private final PrintStream out;
    private final BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

    private int termWidth = 100;
    private int inner = 90;      // text width inside the box
    private int margin = 4;      // space left of the box

    public Screen() {
        PrintStream p;
        try {
            // UTF-8 so the box lines draw correctly on Windows too
            p = new PrintStream(new FileOutputStream(FileDescriptor.out), false, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            p = System.out;
        }
        out = p;
        enableAnsiOnWindows();
    }

    // Older Windows consoles need this once to understand colours
    private void enableAnsiOnWindows() {
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            try {
                new ProcessBuilder("cmd", "/c", "").inheritIO().start().waitFor();
            } catch (Exception e) {
                // ignore
            }
        }
    }

    // ---------- Helpers ----------

    public static String col(String color, String text) { return color + text + WHITE; }

    public static String bold(String text) { return BOLD + text + NORMAL; }

    private static int visLen(String s) {
        return ANSI.matcher(s).replaceAll("").length();
    }

    private static String spaces(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(' ');
        return sb.toString();
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    // "ADD BOOK" -> "A D D   B O O K"  (looks bigger in a terminal)
    public static String spaced(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') sb.append("  ");
            else sb.append(c).append(i < s.length() - 1 ? " " : "");
        }
        return sb.toString();
    }

    // How many columns wide is the terminal?
    private int detectWidth() {
        int w = askTerminal();
        if (w <= 0) {
            try {
                String env = System.getenv("COLUMNS");
                if (env != null) w = Integer.parseInt(env.trim());
            } catch (NumberFormatException e) {
                w = 0;
            }
        }
        if (w <= 0) w = 100;
        return Math.max(MIN_WIDTH, Math.min(w, 400));
    }

    private int askTerminal() {
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        try {
            ProcessBuilder pb = windows
                    ? new ProcessBuilder("cmd", "/c", "mode con")
                    : new ProcessBuilder("sh", "-c", "stty size < /dev/tty");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String text = new String(p.getInputStream().readAllBytes());
            p.waitFor();

            if (windows) {
                Matcher m = Pattern.compile("(?i)columns[^0-9]*(\\d+)").matcher(text);
                if (m.find()) return Integer.parseInt(m.group(1));
                List<Integer> nums = new ArrayList<>();
                Matcher n = Pattern.compile("(\\d+)").matcher(text);
                while (n.find()) nums.add(Integer.parseInt(n.group(1)));
                if (nums.size() >= 2) return nums.get(1);   // 1st = lines, 2nd = columns
            } else {
                String[] t = text.trim().split("\\s+");
                if (t.length == 2) return Integer.parseInt(t[1]);
            }
        } catch (Exception e) {
            // fall through
        }
        return 0;
    }

    // ---------- Drawing ----------

    // One full row of the box. 'content' may contain colours but must fit in 'inner'.
    private void emit(String content) {
        int pad = Math.max(0, inner - visLen(content));
        out.print(SCREEN_BG + spaces(margin) + BORDER_BG + " " + BOX_BG + WHITE + content
                + spaces(pad) + BORDER_BG + " " + SCREEN_BG + ESC + "K\n");
    }

    private void gap() {
        out.print(SCREEN_BG + ESC + "K\n");
    }

    // Clears the screen and draws the top of the box with a centered title
    public void begin(String title, String subtitle) {
        termWidth = detectWidth();
        int boxWidth = Math.min(MAX_BOX, termWidth - 6);
        inner = boxWidth - 2;
        margin = (termWidth - boxWidth) / 2;

        out.print(SCREEN_BG + ESC + "H" + ESC + "2J");
        gap();
        out.print(SCREEN_BG + spaces(margin) + BORDER_BG + spaces(inner + 2) + SCREEN_BG + ESC + "K\n");
        emit("");
        center(TEAL + BOLD + title + NORMAL + WHITE);
        center(MUTED + subtitle + WHITE);
        emit("");
        rule();
    }

    public void end() {
        out.print(SCREEN_BG + spaces(margin) + BORDER_BG + spaces(inner + 2) + SCREEN_BG + ESC + "K\n");
        gap();
        out.flush();
    }

    public void blank() { emit(""); }

    public void rule() {
        emit(spaces(3) + MUTED + repeat("-", inner - 6) + WHITE);
    }

    public void center(String s) {
        int left = Math.max(0, (inner - visLen(s)) / 2);
        emit(spaces(left) + s);
    }

    // Indented line (long text is wrapped to fit)
    public void line(String s) {
        for (String part : wrap(s, inner - 8)) emit(spaces(4) + part);
    }

    // Lines that share one left edge, with the whole block centered
    public void centerBlock(List<String> lines) {
        int widest = 0;
        for (String l : lines) widest = Math.max(widest, visLen(l));
        int left = Math.max(0, (inner - widest) / 2);
        for (String l : lines) emit(spaces(left) + l);
    }

    // "Label ........ value" line used on detail screens
    public void detail(String label, String value) {
        String l = label;
        while (l.length() < 12) l += " ";
        emit(spaces(6) + MUTED + l + WHITE + value);
    }

    public void success(String msg) { message(GREEN, "[OK] ", msg); }

    public void error(String msg) { message(RED, "[X] ", msg); }

    public void info(String msg) { message(YELLOW, "[!] ", msg); }

    public void hint(String msg) {
        for (String part : wrap(msg, inner - 8)) emit(spaces(4) + MUTED + part + WHITE);
    }

    private void message(String color, String symbol, String msg) {
        boolean first = true;
        for (String para : msg.split("\n")) {
            for (String part : wrap(para, inner - 8 - symbol.length())) {
                emit(spaces(4) + color + (first ? symbol : spaces(symbol.length())) + part + WHITE);
                first = false;
            }
        }
    }

    // Simple word wrap
    private static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        if (visLen(text) <= width) {
            lines.add(text);
            return lines;
        }
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            if (cur.length() > 0 && cur.length() + 1 + word.length() > width) {
                lines.add(cur.toString());
                cur = new StringBuilder();
            }
            if (cur.length() > 0) cur.append(' ');
            cur.append(word);
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    // ---------- Table ----------

    private static String fit(String s, int width) {
        if (s.length() > width) return s.substring(0, Math.max(1, width - 3)) + "...";
        return s + spaces(width - s.length());
    }

    // colors[i] = colour of column i (null = normal)
    public void table(String[] heads, List<String[]> rows, String[] colors) {
        int n = heads.length;
        int[] w = new int[n];
        for (int i = 0; i < n; i++) w[i] = heads[i].length();
        for (String[] r : rows) {
            for (int i = 0; i < n; i++) w[i] = Math.max(w[i], r[i].length());
        }

        int gapW = 3;
        int avail = inner - 8 - gapW * (n - 1);
        while (sum(w) > avail) {
            int k = 0;
            for (int i = 1; i < n; i++) if (w[i] > w[k]) k = i;
            if (w[k] <= 8) break;
            w[k]--;
        }
        int tableW = sum(w) + gapW * (n - 1);
        int lead = Math.max(2, (inner - tableW) / 2);

        StringBuilder head = new StringBuilder(spaces(lead));
        for (int i = 0; i < n; i++) {
            if (i > 0) head.append(spaces(gapW));
            head.append(TEAL).append(BOLD).append(fit(heads[i], w[i])).append(NORMAL);
        }
        emit(head.toString() + WHITE);
        emit(spaces(lead) + MUTED + repeat("-", tableW) + WHITE);

        for (String[] r : rows) {
            StringBuilder sb = new StringBuilder(spaces(lead));
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append(spaces(gapW));
                String color = (colors != null && colors[i] != null) ? colors[i] : WHITE;
                sb.append(color).append(fit(r[i], w[i]));
            }
            emit(sb.toString() + WHITE);
        }
    }

    private static int sum(int[] a) {
        int s = 0;
        for (int x : a) s += x;
        return s;
    }

    // ---------- Input ----------

    // Draws a full row (so the right border stays), then puts the cursor after the label
    public String prompt(String label) {
        String shown = spaces(4) + TEAL + "> " + WHITE + label + " ";
        int pad = Math.max(1, inner - visLen(shown));
        out.print(SCREEN_BG + spaces(margin) + BORDER_BG + " " + BOX_BG + WHITE + shown + spaces(pad)
                + BORDER_BG + " " + BOX_BG + WHITE + ESC + (pad + 1) + "D");
        out.flush();
        try {
            String s = in.readLine();
            if (s == null) {          // input closed (Ctrl+Z / Ctrl+D)
                out.print(ESC + "0m\n");
                out.flush();
                System.exit(0);
            }
            return s.trim();
        } catch (IOException e) {
            return "";
        }
    }

    public void pause() {
        blank();
        prompt(MUTED + "Press Enter to continue" + WHITE);
    }

    public void goodbye() {
        out.print(ESC + "0m");
        out.flush();
    }
}

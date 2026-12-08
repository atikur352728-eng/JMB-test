import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class TypingApp {

    // বাংলা ৫০টি বর্ণ (স্বরবর্ণ + ব্যঞ্জনবর্ণ)
    private static final String BANGLA_50 = "অ আ ই ঈ উ ঊ ঋ এ ঐ ও ঔ ক খ গ ঘ ঙ চ ছ জ ঝ ঞ ট ঠ ড ঢ ণ ত থ দ ধ ন প ফ ব ভ ম য র ল শ ষ স হ ড় ঢ़ য় ৎ ং ঃ ঁ";

    // Java লুপ দিয়ে ইংরেজি বড় ও ছোট হাতের বর্ণ (A a B b ... Z z) তৈরি
    private static String getEnglishUpperLower(boolean shuffle) {
        List<String> letters = new ArrayList<>();
        for (char c = 'A'; c <= 'Z'; c++) {
            letters.add(c + " " + Character.toLowerCase(c));
        }
        if (shuffle) {
            Collections.shuffle(letters);
        }
        return String.join(" ", letters);
    }

    // বাংলা বর্ণ এলোমেলো (Shuffle) করার মেথড
    private static String getBanglaLetters(boolean shuffle) {
        List<String> list = new ArrayList<>(List.of(BANGLA_50.split(" ")));
        if (shuffle) {
            Collections.shuffle(list);
        }
        return String.join(" ", list);
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // মূল পেজ: HTML রিটার্ন করে
        server.createContext("/", exchange -> {
            String html = buildHtmlPage(BANGLA_50, "bangla_serial");
            sendHtml(exchange, html);
        });

        // মোড পরিবর্তন করলে Java থেকে নতুন টেক্সট দিয়ে HTML পেজ পাঠায়
        server.createContext("/practice", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String mode = "bangla_serial";
            if (query != null && query.contains("mode=")) {
                mode = query.split("mode=")[1].split("&")[0];
            }

            String text;
            switch (mode) {
                case "bangla_random":
                    text = getBanglaLetters(true);
                    break;
                case "eng_serial":
                    text = getEnglishUpperLower(false);
                    break;
                case "eng_random":
                    text = getEnglishUpperLower(true);
                    break;
                default:
                    text = getBanglaLetters(false);
                    break;
            }

            sendHtml(exchange, buildHtmlPage(text, mode));
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Java Server running at: http://localhost:8080");
    }

    private static void sendHtml(HttpExchange exchange, String html) throws IOException {
        byte[] response = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    // ২. HTML অংশ — ওয়েবসাইটের ডিজাইন ও টাইপিং বক্স
    private static String buildHtmlPage(String targetText, String selectedMode) {
        return """
        <!DOCTYPE html>
        <html lang="bn">
        <head>
            <meta charset="UTF-8">
            <title>Java + HTML Typing Trainer</title>
            <style>
                body { font-family: Arial, sans-serif; background: #111827; color: #f9fafb; margin: 40px; }
                .box { max-width: 800px; margin: auto; background: #1f2937; padding: 25px; border-radius: 10px; }
                h2 { color: #60a5fa; text-align: center; }
                .target { background: #111827; padding: 18px; border-radius: 8px; font-size: 24px; line-height: 1.8; margin: 15px 0; text-align: center; }
                textarea { width: 100%; height: 100px; font-size: 18px; padding: 10px; border-radius: 6px; box-sizing: border-box; }
                .info { display: flex; justify-content: space-between; margin-top: 15px; font-size: 18px; font-weight: bold; color: #34d399; }
                select, button { padding: 8px 12px; font-size: 15px; border-radius: 5px; }
            </style>
        </head>
        <body>
            <div class="box">
                <h2>বাংলা ও ইংরেজি টাইপিং প্র্যাকটিস (Java + HTML)</h2>

                <!-- HTML Form দিয়ে Java Server-এ মোড পাঠানো হচ্ছে -->
                <form action="/practice" method="get">
                    <label for="mode">মোড সিলেক্ট করুন: </label>
                    <select name="mode" id="mode">
                        <option value="bangla_serial" %s>বাংলা ৫০ বর্ণ (সিরিয়াল)</option>
                        <option value="bangla_random" %s>বাংলা ৫০ বর্ণ (এলোমেলো)</option>
                        <option value="eng_serial" %s>English A a - Z z (Serial)</option>
                        <option value="eng_random" %s>English A a - Z z (Random)</option>
                    </select>
                    <button type="submit">নতুন টেক্সট আনুন</button>
                </form>

                <!-- Java থেকে আসা বর্ণগুলো এখানে HTML-এ দেখানো হচ্ছে -->
                <div class="target" id="targetText">%s</div>

                <textarea id="typedBox" placeholder="এখানে টাইপ করুন..." oninput="checkTyping()"></textarea>

                <div class="info">
                    <div>সময়: <span id="sec">0</span>s</div>
                    <div>WPM: <span id="wpm">0</span></div>
                    <div>Accuracy: <span id="acc">100</span>%</div>
                </div>
            </div>

            <script>
                let startTime = null;
                let timerId = null;

                function checkTyping() {
                    const target = document.getElementById("targetText").innerText;
                    const typed = document.getElementById("typedBox").value;

                    if (!startTime && typed.length > 0) {
                        startTime = Date.now();
                        timerId = setInterval(() => {
                            const elapsedSec = Math.floor((Date.now() - startTime) / 1000);
                            document.getElementById("sec").innerText = elapsedSec;
                            calcResult(target, typed, elapsedSec);
                        }, 1000);
                    }
                    const elapsedSec = startTime ? Math.max(1, Math.floor((Date.now() - startTime) / 1000)) : 1;
                    calcResult(target, typed, elapsedSec);
                }

                function calcResult(target, typed, elapsedSec) {
                    let correct = 0;
                    for (let i = 0; i < typed.length; i++) {
                        if (typed[i] === target[i]) correct++;
                    }
                    const minutes = elapsedSec / 60;
                    const wpm = Math.round((correct / 5) / minutes);
                    const acc = typed.length > 0 ? Math.round((correct / typed.length) * 100) : 100;

                    document.getElementById("wpm").innerText = wpm;
                    document.getElementById("acc").innerText = acc;
                }
            </script>
        </body>
        </html>
        """.formatted(
            "bangla_serial".equals(selectedMode) ? "selected" : "",
            "bangla_random".equals(selectedMode) ? "selected" : "",
            "eng_serial".equals(selectedMode) ? "selected" : "",
            "eng_random".equals(selectedMode) ? "selected" : "",
            targetText
        );
    }
}
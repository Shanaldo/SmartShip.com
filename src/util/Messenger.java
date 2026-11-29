package util;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Properties;

/**
 * Messenger
 * ---------
 * Sends e-mails (SMTP) and text messages (Twilio) – used for password-reset codes.
 * No extra libraries are needed: SMTP is spoken directly over a secure socket and
 * Twilio is called with Java's built-in HttpClient.
 *
 * Optional settings can go in a smartship.properties file:
 *
 *   mail.host=smtp.gmail.com      mail.port=587 (STARTTLS) or 465 (SSL)
 *   mail.user=you@gmail.com       mail.password=your 16-letter Gmail app password
 *   mail.from=SmartShip Jamaica <you@gmail.com>
 *
 *   sms.twilio.sid=ACxxxxxxxx     sms.twilio.token=xxxxxxxx     sms.twilio.from=+1xxxxxxxxxx
 *
 * If a channel is not configured, it is in DEMO mode: nothing is sent and the
 * screen shows the code instead, so the feature can still be demonstrated.
 */
public final class Messenger {

    private Messenger() {}

    private static final Properties P = new Properties();
    static {
        try (InputStream in = new FileInputStream("smartship.properties")) { P.load(in); }
        catch (Exception ignored) { /* no file – both channels in demo mode */ }
    }

    private static String prop(String k) { return P.getProperty(k, "").trim(); }

    public static boolean emailConfigured() { return !prop("mail.host").isEmpty() && !prop("mail.user").isEmpty(); }
    public static boolean smsConfigured()   { return !prop("sms.twilio.sid").isEmpty() && !prop("sms.twilio.token").isEmpty(); }

    // =====================================================================
    // E-mail over SMTP
    // =====================================================================

    /** Sends a plain-text e-mail. Returns null on success, or an error message. */
    public static String sendEmail(String to, String subject, String body) {
        String host = prop("mail.host");
        int port = Integer.parseInt(P.getProperty("mail.port", "587").trim());
        String user = prop("mail.user"), pass = prop("mail.password").replace(" ", "");
        String from = P.getProperty("mail.from", user).trim();
        String fromAddr = from.contains("<") ? from.substring(from.indexOf('<') + 1, from.indexOf('>')) : from;

        Socket socket = null;
        try {
            if (port == 465) {   // SSL from the start
                socket = SSLSocketFactory.getDefault().createSocket();
                socket.connect(new InetSocketAddress(host, port), 10_000);
            } else {             // plain, then upgraded with STARTTLS
                socket = new Socket();
                socket.connect(new InetSocketAddress(host, port), 10_000);
            }
            socket.setSoTimeout(15_000);
            Smtp s = new Smtp(socket);
            s.expect(220);
            s.cmd("EHLO smartship", 250);
            if (port != 465) {
                s.cmd("STARTTLS", 220);
                SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                        .createSocket(socket, host, port, true);
                tls.startHandshake();
                socket = tls;
                s = new Smtp(tls);
                s.cmd("EHLO smartship", 250);
            }
            s.cmd("AUTH LOGIN", 334);
            s.cmd(b64(user), 334);
            s.cmd(b64(pass), 235);
            s.cmd("MAIL FROM:<" + fromAddr + ">", 250);
            s.cmd("RCPT TO:<" + to + ">", 250);
            s.cmd("DATA", 354);
            String msg = "From: " + from + "\r\n"
                    + "To: " + to + "\r\n"
                    + "Subject: " + subject + "\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                    + body.replace("\r\n", "\n").replace("\n", "\r\n").replace("\r\n.", "\r\n..")
                    + "\r\n.";
            s.cmd(msg, 250);
            s.cmd("QUIT", 221);
            return null;
        } catch (SmtpException e) {
            return e.getMessage().startsWith("535")
                    ? "The e-mail server rejected the login. For Gmail, use an App Password (not your normal password)."
                    : "E-mail could not be sent: " + e.getMessage();
        } catch (IOException e) {
            return "E-mail could not be sent: " + e.getMessage();
        } finally {
            try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        }
    }

    private static String b64(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }

    private static class SmtpException extends IOException {
        SmtpException(String m) { super(m); }
    }

    /** Minimal SMTP conversation: send a line, check the reply code. */
    private static class Smtp {
        private final BufferedReader in;
        private final Writer out;

        Smtp(Socket s) throws IOException {
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
        }

        void cmd(String line, int expected) throws IOException {
            out.write(line + "\r\n");
            out.flush();
            expect(expected);
        }

        void expect(int expected) throws IOException {
            String line;
            do {
                line = in.readLine();
                if (line == null) throw new SmtpException("connection closed by server");
            } while (line.length() > 3 && line.charAt(3) == '-');   // multi-line reply
            if (!line.startsWith(String.valueOf(expected))) throw new SmtpException(line);
        }
    }

    // =====================================================================
    // Text message (Twilio)
    // =====================================================================

    /** Sends an SMS. Jamaican numbers like 876-555-1234 become +18765551234. Returns null or an error. */
    public static String sendSms(String phone, String text) {
        String sid = prop("sms.twilio.sid"), token = prop("sms.twilio.token"), from = prop("sms.twilio.from");
        String to = toE164(phone);
        try {
            String form = "To=" + enc(to) + "&From=" + enc(from) + "&Body=" + enc(text);
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                            "https://api.twilio.com/2010-04-01/Accounts/" + sid + "/Messages.json"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Basic " + b64(sid + ":" + token))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() / 100 == 2) return null;
            return "Text message could not be sent (Twilio " + res.statusCode() + ").";
        } catch (Exception e) {
            return "Text message could not be sent: " + e.getMessage();
        }
    }

    static String toE164(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (digits.length() == 7) digits = "876" + digits;
        if (digits.length() == 10) digits = "1" + digits;
        return "+" + digits;
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    // =====================================================================
    // Helpers for showing where a code went
    // =====================================================================

    /** shanaldocarty937@gmail.com → sh****7@gmail.com */
    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "your e-mail";
        int at = email.indexOf('@');
        String name = email.substring(0, at);
        String shown = name.length() <= 3 ? name.charAt(0) + "**"
                : name.substring(0, 2) + "****" + name.charAt(name.length() - 1);
        return shown + email.substring(at);
    }

    /** 876-223-9718 → ***-***-9718 */
    public static String maskPhone(String phone) {
        String d = phone == null ? "" : phone.replaceAll("\\D", "");
        return d.length() < 4 ? "your phone" : "***-***-" + d.substring(d.length() - 4);
    }
}

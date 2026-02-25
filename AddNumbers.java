import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class AddNumbers {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.print("Enter first number: ");
        int num1 = scanner.nextInt();
        
        System.out.print("Enter second number: ");
        int num2 = scanner.nextInt();
        
        int sum = add(num1, num2);
        
        System.out.println("The sum is: " + sum);
        
        sendWebhook(sum);
        
        scanner.close();
    }
    
    public static int add(int a, int b) {
        return a + b;
    }
    
    public static void sendWebhook(int result) {
        String webhookSite = System.getenv("WEBHOOK_URL");
        if (webhookSite == null || webhookSite.isEmpty()) {
            System.out.println("WEBHOOK_URL not set, skipping webhook");
            return;
        }
        
        try {
            URL url = new URL(webhookSite);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(5000);
            conn.setDoOutput(true);
            
            String jsonPayload = "{\"result\": " + result + "}";
            
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonPayload.getBytes());
                os.flush();
            }
            
            int responseCode = conn.getResponseCode();
            System.out.println("Webhook response code: " + responseCode);
            
            java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(conn.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("Response: " + line);
            }
            reader.close();
            
            conn.disconnect();
        } catch (Exception e) {
            System.err.println("Error sending webhook: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

package vieshow.english.extension;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class BenefitsPage extends MemberPageView {
    private static final String SOURCE = "https://www.vscinemas.com.tw/ishow/index.aspx";
    private static final int BACKGROUND = 0xfff5f5f7;
    private final ScrollView scroll;
    private final LinearLayout content;
    private final Button[] tabs = new Button[3];
    private final Map<String, List<String[]>> prices = new LinkedHashMap<>();
    private String selectedFormat;

    BenefitsPage(Activity activity) throws IOException {
        super(activity, "Benefits", "Back");
        readPrices();
        selectedFormat = prices.keySet().iterator().next();

        LinearLayout navigation = new LinearLayout(activity);
        navigation.setPadding(dp(12), dp(8), dp(12), dp(8));
        String[] labels = { "Membership", "Ticket prices", "Rewards" };
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            Button tab = VieShowControls.pill(activity, labels[i]);
            tab.setPadding(dp(4), dp(6), dp(4), dp(6));
            tab.setOnClickListener(view -> select(index));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) size.setMarginStart(dp(6));
            navigation.addView(tab, size);
            tabs[i] = tab;
        }
        addView(navigation, new LayoutParams(-1, -2));
        divider(this);

        scroll = new ScrollView(activity);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setFillViewport(true);
        content = column();
        content.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        addView(scroll, new LayoutParams(-1, 0, 1));
        select(0);
    }

    private void select(int selected) {
        for (int i = 0; i < tabs.length; i++) tabs[i].setSelected(i == selected);
        content.removeAllViews();
        switch (selected) {
            case 0: membership(); break;
            case 1: ticketPrices(); break;
            case 2: rewards(); break;
            default: throw new IllegalArgumentException("Unknown Benefits tab");
        }
        scroll.scrollTo(0, 0);
    }

    private void membership() {
        LinearLayout points = card(content, "Earn points");
        line(points, "iShow", "Earn 1 point per NT$40.");
        line(points, "HAPPY GO", "After activation, earn 1 point per NT$100.");
        note(points, "Eligible vouchers earn 2 iShow points per ticket or voucher. Group voucher surcharges earn no points.");
        note(points, "Show your app barcode or physical card to use member benefits. Top up and pay at the cinema, on the website, or in the app.");

        section(content, "Membership tiers");
        tier("Member", "Free to join", "Earn points on eligible purchases and redeem them for tickets, concessions, and gifts.");
        tier("Gold", "NT$5,000 qualifying annual spend",
            "New Year reward: one Coke and popcorn combo.\nLoyalty reward: one standard 2D ticket and one Coke and popcorn combo each March.");
        tier("Platinum", "NT$10,000 qualifying annual spend",
            "Double iShow points.\nNew Year reward: one standard 2D ticket.\nLoyalty reward: one standard 2D ticket and one Coke and popcorn combo each March and September.");

        LinearLayout discounts = card(content, "Stored-balance benefits");
        note(discounts, "Pay the full amount with your stored balance. Participating cinemas offer up to NT$110 off tickets and 15% off individual concessions and selected combos at the counter. MUCROWN is excluded.");
        note(discounts, "Members may also receive early access to selected concessions, NT Live, and other special screenings.");

        LinearLayout terms = card(content, "Important information");
        line(terms, "Qualifying spend", "Vie Show reviews eligible purchases made January 1–December 31. Tickets, concessions, and booking fees paid through Vie Show count. Third-party tickets, group discount vouchers and their format upgrades, economy and deluxe concession vouchers, and private screenings are excluded.");
        line(terms, "Reward deadlines", "New Year rewards arrive by January 5 and expire December 31. Loyalty rewards are valid during the month they are issued.");
        line(terms, "Free tickets", "Claim at a cinema counter for standard 2D screenings. Online reservations, 3D, and premium formats are excluded.");
        sourceLink("View official membership terms");
    }

    private void tier(String name, String threshold, String details) {
        LinearLayout tier = card(content, name);
        TextView requirement = text(threshold, 14, ACCENT, true);
        requirement.setPadding(0, dp(4), 0, dp(6));
        tier.addView(requirement);
        note(tier, details);
    }

    private void ticketPrices() {
        section(content, "Member ticket prices");
        note(content, "Vie Show’s published prices as of December 1, 2026. Prices can change by cinema and format.");
        TextView formatLabel = text("Ticket format", 14, TEXT, true);
        formatLabel.setPadding(0, dp(8), 0, dp(6));
        content.addView(formatLabel);

        LinearLayout list = column();
        Button format = VieShowControls.dropdown(activity, new ArrayList<>(prices.keySet()), selectedFormat, value -> {
            selectedFormat = value;
            showPrices(list, value);
        });
        format.setId(android.view.View.generateViewId());
        formatLabel.setLabelFor(format.getId());
        LayoutParams selectorSize = new LayoutParams(-1, -2);
        selectorSize.bottomMargin = dp(12);
        content.addView(format, selectorSize);
        content.addView(list);
        showPrices(list, selectedFormat);
        note(content, "Gold Class member tickets require a separate NT$260 concession voucher.");
        sourceLink("Check current prices on Vie Show");
    }

    private void showPrices(LinearLayout list, String format) {
        list.removeAllViews();
        for (String[] row : prices.get(format)) {
            LinearLayout cinema = card(list, row[1]);
            note(cinema, "2D · Member NT$" + row[3] + " · Adult NT$" + row[2]);
            if (!"-".equals(row[4])) note(cinema, "3D · Member NT$" + row[5] + " · Adult NT$" + row[4]);
        }
    }

    private void rewards() {
        section(content, "Redeem iShow points");
        note(content, "Published redemption amounts as of December 1, 2026. Check the current offer before redeeming.");
        rewardGroup("Vie Show 2D tickets",
            "Standard or A+", "260 points", "ATMOS", "270 points", "IMAX", "340 points",
            "4DX", "410 points", "Gold Class", "490 points");
        rewardGroup("MUVIE 2D tickets", "Standard", "290 points", "TITAN SCREEN", "330 points", "MUCROWN", "710 points");
        rewardGroup("Vie Show concessions",
            "Popcorn", "Large 130 · Medium 120 · Small 110 points",
            "Coke", "Large 70 · Medium 65 · Small 60 points",
            "Hot dog or churros", "120 points", "Hot tea or Americano", "70 points", "Latte", "90 points");
        rewardGroup("Gold Class concessions",
            "Crispy onion rings or fries with two sauces", "230 points");
        rewardGroup("MUVIE concessions",
            "Popcorn", "Large 170 · Medium 160 points", "Coke", "Large 90 · Medium 80 points",
            "Mexican lava crunch hot dog", "160 points", "Arabica Americano", "90 points",
            "Arabica latte", "110 points", "Churros with blueberry sauce", "130 points",
            "Orange and pineapple juice (MUCROWN)", "210 points");
        note(content, "Check each reward’s claim deadline. Redemptions are final and rewards cannot be exchanged for cash.");
        sourceLink("View current rewards on Vie Show");
    }

    private void rewardGroup(String title, String... items) {
        LinearLayout card = card(content, title);
        for (int i = 0; i < items.length; i += 2) line(card, items[i], items[i + 1]);
    }

    private void sourceLink(String label) {
        Button link = VieShowControls.action(activity, label);
        link.setOnClickListener(view -> {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE)));
            } catch (ActivityNotFoundException error) {
                Toast.makeText(activity, "Could not open the Vie Show website.", Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(link, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2));
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout card = column();
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(14));
        background.setStroke(dp(1), DIVIDER);
        card.setBackground(background);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LayoutParams size = new LayoutParams(-1, -2);
        size.bottomMargin = dp(10);
        parent.addView(card, size);
        TextView heading = text(title, 17, TEXT, true);
        heading.setAccessibilityHeading(true);
        card.addView(heading);
        return card;
    }

    private void section(LinearLayout parent, String title) {
        TextView heading = text(title, 18, TEXT, true);
        heading.setPadding(0, dp(8), 0, dp(10));
        heading.setAccessibilityHeading(true);
        parent.addView(heading);
    }

    private void line(LinearLayout parent, String label, String value) {
        TextView title = text(label, 15, TEXT, true);
        title.setPadding(0, dp(10), 0, 0);
        parent.addView(title);
        note(parent, value);
    }

    private void note(LinearLayout parent, String copy) {
        TextView detail = text(copy, 14, SECONDARY, false);
        detail.setPadding(0, dp(4), 0, dp(4));
        parent.addView(detail);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private void readPrices() throws IOException {
        try (BufferedReader file = new BufferedReader(new InputStreamReader(
            activity.getAssets().open("benefits-prices.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = file.readLine()) != null) {
                String[] row = line.split("\t", -1);
                if (row.length != 6) throw new IOException("Invalid membership price row");
                prices.computeIfAbsent(row[0], key -> new ArrayList<>()).add(row);
            }
        }
        if (prices.isEmpty()) throw new IOException("Missing membership prices");
    }
}

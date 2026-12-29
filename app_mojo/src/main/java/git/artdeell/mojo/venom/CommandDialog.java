package git.artdeell.mojo.venom;

import android.app.AlertDialog;
import android.content.Context;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import git.artdeell.mojo.R;
import git.artdeell.mojo.input.ControlData;
import git.artdeell.mojo.input.ControlLayout;

/** "Add command button": a control button that types chat commands for you. */
public final class CommandDialog {
    private CommandDialog() { }

    private static final String[][] TEMPLATES = {
            {"Day", "/time set day"},
            {"Clear", "/weather clear"},
            {"Creative", "/gamemode creative"},
            {"Survival", "/gamemode survival"},
            {"Heal", "/effect give @s minecraft:instant_health 1 10"},
            {"Fly up", "/tp @s ~ ~10 ~"},
            {"Spawn", "/tp @s 0 100 0"},
            {"Keep inv", "/gamerule keepInventory true"},
    };

    public static void show(Context c, ControlLayout layout) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        final EditText name = new EditText(c);
        name.setHint("Button name (e.g. Day)");
        name.setSingleLine(true);
        l.addView(name);
        final EditText cmd = new EditText(c);
        cmd.setHint("/time set day\ndelay:500\nhello everyone");
        cmd.setMinLines(4);
        cmd.setGravity(android.view.Gravity.TOP);
        cmd.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        l.addView(cmd);
        TextView hint = VenomUi.text(c, "One command per line. delay:500 waits half a second. Tap a template to fill:", 12,
                c.getResources().getColor(R.color.secondary_text), false);
        hint.setPadding(0, VenomUi.dp(c, 6), 0, VenomUi.dp(c, 4));
        l.addView(hint);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        LinearLayout row = new LinearLayout(c);
        hs.addView(row);
        for (String[] t : TEMPLATES) {
            TextView chip = VenomUi.text(c, t[0], 12, 0xFFFFFFFF, true);
            chip.setBackgroundResource(R.drawable.bg_icon_chip);
            chip.setPadding(VenomUi.dp(c, 10), VenomUi.dp(c, 6), VenomUi.dp(c, 10), VenomUi.dp(c, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(VenomUi.dp(c, 6));
            chip.setOnClickListener(v -> {
                String cur = cmd.getText().toString();
                cmd.setText(cur.isEmpty() ? t[1] : cur + "\n" + t[1]);
                cmd.setSelection(cmd.getText().length());
                if (name.getText().length() == 0) name.setText(t[0]);
            });
            row.addView(chip, lp);
        }
        l.addView(hs);
        l.addView(VenomUi.text(c, "Commands only work where you are allowed to use them (your world with cheats, or as operator).", 11,
                c.getResources().getColor(R.color.secondary_text), false));
        new AlertDialog.Builder(c).setTitle("Add command button").setView(l)
                .setPositiveButton("Add", (d, w) -> {
                    String script = cmd.getText().toString().trim();
                    if (script.isEmpty()) return;
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = "CMD";
                    ControlData cd = new ControlData(n);
                    cd.command = script;
                    layout.addControlButton(cd);
                })
                .setNegativeButton("Cancel", null).show();
    }

    /** Edit the name and script of an existing command button. */
    public static void edit(Context c, git.artdeell.mojo.input.buttons.ControlButton btn) {
        ControlData cd = btn.getProperties();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        final EditText name = new EditText(c);
        name.setSingleLine(true);
        name.setText(cd.name);
        l.addView(name);
        final EditText cmd = new EditText(c);
        cmd.setMinLines(4);
        cmd.setGravity(android.view.Gravity.TOP);
        cmd.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        cmd.setText(cd.command);
        l.addView(cmd);
        l.addView(VenomUi.text(c, "One command per line. delay:500 waits half a second.", 12,
                c.getResources().getColor(R.color.secondary_text), false));
        new AlertDialog.Builder(c).setTitle("Edit command button").setView(l)
                .setPositiveButton("Save", (d, w) -> {
                    String script = cmd.getText().toString().trim();
                    if (script.isEmpty()) return;
                    String n = name.getText().toString().trim();
                    cd.name = n.isEmpty() ? "CMD" : n;
                    cd.command = script;
                    btn.updateProperties();
                })
                .setNegativeButton("Cancel", null).show();
    }
}

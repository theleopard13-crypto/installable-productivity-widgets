package app.dotwidgets;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Edits the tasks (one a line) or the note. What is typed is saved on the way out. */
public class EditActivity extends Activity {
    private EditText field;
    private boolean tasks;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tasks = "tasks".equals(getIntent().getStringExtra("what"));
        int p = Math.round(18 * getResources().getDisplayMetrics().density);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setPadding(p, p, p, p);
        TextView t = new TextView(this);
        t.setText(tasks ? "Tasks, one per line" : "Note"); t.setTextSize(20); t.setTextColor(0xFFFFFFFF); t.setPadding(0, p / 2, 0, p);
        page.addView(t);
        field = new EditText(this);
        field.setId(android.R.id.edit);
        field.setBackgroundResource(R.drawable.field); field.setPadding(p, p, p, p); field.setTextColor(Dot.FG); field.setHintTextColor(Dot.DIM); field.setTextSize(17);
        field.setGravity(Gravity.TOP); field.setHint(tasks ? "Call the bank\nBuy groceries" : "Write anything");
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        page.addView(field, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.END); row.setPadding(0, p / 2, 0, 0);
        if (tasks) {
            row.addView(button("Untick all", () -> { save(); List<Store.Task> l = Store.tasks(this); for (Store.Task x : l) x.done = false; Store.saveTasks(this, l); finish(); }));
            row.addView(button("Clear done", () -> { save(); List<Store.Task> l = Store.tasks(this); l.removeIf(x -> x.done); Store.saveTasks(this, l); load(); }));
        }
        row.addView(button("Save", this::finish));
        page.addView(row);
        setContentView(page);
        if (b == null) load();
        field.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private Button button(String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setOnClickListener(v -> r.run()); return b; }

    private void load() {
        if (!tasks) { field.setText(Store.p(this).getString("note", "")); return; }
        StringBuilder s = new StringBuilder();
        for (Store.Task t : Store.tasks(this)) s.append(t.text).append('\n');
        field.setText(s); field.setSelection(s.length());
    }

    private void save() {
        if (tasks) Store.setTaskLines(this, field.getText().toString());
        else Store.p(this).edit().putString("note", field.getText().toString()).apply();
    }

    @Override protected void onPause() { super.onPause(); save(); W.refresh(this); }
}

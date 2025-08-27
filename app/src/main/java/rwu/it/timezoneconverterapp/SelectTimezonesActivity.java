package rwu.it.timezoneconverterapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

public class SelectTimezonesActivity extends AppCompatActivity {

    private static final String PREFS = "tz_prefs";
    private static final String KEY_SELECTED_TZS = "selected_timezones";

    private ArrayList<String> allTzs;
    private ArrayAdapter<String> adapter;
    private ListView listView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_timezones);

        listView = findViewById(R.id.listView);
        MaterialButton saveButton = findViewById(R.id.saveButton);

        allTzs = new ArrayList<>(Arrays.asList(TimeZone.getAvailableIDs()));
        Collections.sort(allTzs);

        adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_multiple_choice, android.R.id.text1, allTzs);
        listView.setAdapter(adapter);
        listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

        // Pre-check saved ones
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        Set<String> saved = sp.getStringSet(KEY_SELECTED_TZS, new HashSet<>());
        for (int i = 0; i < allTzs.size(); i++) {
            listView.setItemChecked(i, saved.contains(allTzs.get(i)));
        }

        saveButton.setOnClickListener(v -> {
            // Gather checked
            Set<String> selected = new HashSet<>();
            for (int i = 0; i < allTzs.size(); i++) {
                if (listView.isItemChecked(i)) {
                    selected.add(allTzs.get(i));
                }
            }
            // Persist
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putStringSet(KEY_SELECTED_TZS, selected)
                    .apply();
            finish();
        });
    }
}

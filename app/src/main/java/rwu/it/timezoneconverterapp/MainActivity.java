package rwu.it.timezoneconverterapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity {

    // Request codes
    private static final int REQ_PICK_TIMEZONE = 1001;

    // Prefs
    private static final String PREFS = "tz_prefs";
    private static final String KEY_USER_TZ = "user_timezone";
    private static final String KEY_SELECTED_TZS = "selected_timezones";
    private static final String KEY_CURRENT_SELECTED_TZ = "current_selected_timezone";

    // UI
    private Button timeZoneButton, dateButton;
    private TextView userTimeTv, convertedTimeTv, convertedDateTv;
    private ListView listView;
    private SeekBar seekBar;
    private FloatingActionButton fab;

    // Data
    private Date localDate = new Date();
    private TimeZone userTimeZone = TimeZone.getDefault();
    private TimeZone selectedTimeZone = null;

    // Adapter data
    private ArrayAdapter<String> mainAdapter;
    private ArrayList<String> shortListZones = new ArrayList<>();

    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        timeZoneButton = findViewById(R.id.timeZoneButton);
        dateButton = findViewById(R.id.dateButton);
        userTimeTv = findViewById(R.id.userTime);
        convertedTimeTv = findViewById(R.id.convertedTime);
        convertedDateTv = findViewById(R.id.convertedDate);
        listView = findViewById(R.id.listView);
        seekBar = findViewById(R.id.seekBar);
        fab = findViewById(R.id.fab);

        // Load persisted state
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        String savedUserTz = sp.getString(KEY_USER_TZ, TimeZone.getDefault().getID());
        userTimeZone = TimeZone.getTimeZone(savedUserTz);

        Set<String> savedSet = sp.getStringSet(KEY_SELECTED_TZS, null);
        if (savedSet == null || savedSet.isEmpty()) {
            shortListZones.clear();
            shortListZones.addAll(Arrays.asList("Europe/Bucharest", "Europe/London", "Europe/Paris"));
        } else {
            shortListZones.clear();
            shortListZones.addAll(savedSet);
        }

        String savedCurrent = sp.getString(KEY_CURRENT_SELECTED_TZ, null);
        if (savedCurrent != null) selectedTimeZone = TimeZone.getTimeZone(savedCurrent);

        // Buttons
        timeZoneButton.setText(userTimeZone.getID());
        dateButton.setText(DateFormat.getDateInstance().format(localDate));

        timeZoneButton.setOnClickListener(v -> chooseTimezone(v));
        dateButton.setOnClickListener(v -> showDatePicker(v));

        // SeekBar logic (hours 0..23)
        seekBar.setMax(23);
        Calendar cNow = Calendar.getInstance();
        cNow.setTime(localDate);
        userTimeTv.setText(String.format(Locale.getDefault(), "%02d:00", cNow.get(Calendar.HOUR_OF_DAY)));
        seekBar.setProgress(cNow.get(Calendar.HOUR_OF_DAY));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int value, boolean fromUser) {
                // Update localDate hour and display
                Calendar c = Calendar.getInstance();
                c.setTime(localDate);
                c.set(Calendar.HOUR_OF_DAY, value);
                if (fromUser) c.set(Calendar.MINUTE, 0);
                localDate = c.getTime();
                userTimeTv.setText(String.format(Locale.getDefault(), "%02d:00", value));
                convertDate(userTimeZone, selectedTimeZone);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // List of target timezones (single choice)
        mainAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_activated_1,
                android.R.id.text1,
                shortListZones);
        listView.setAdapter(mainAdapter);
        listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedTimeZone = TimeZone.getTimeZone(shortListZones.get(position));
            // Save current selected zone
            getSharedPreferences(PREFS, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CURRENT_SELECTED_TZ, selectedTimeZone.getID())
                    .apply();
            listView.setItemChecked(position, true);
            convertDate(userTimeZone, selectedTimeZone);
        });

        // Pre-select current selected destination if present
        if (selectedTimeZone != null) {
            int idx = shortListZones.indexOf(selectedTimeZone.getID());
            if (idx >= 0) {
                listView.post(() -> {
                    listView.setItemChecked(idx, true);
                    listView.setSelection(idx);
                });
            }
        }

        // FAB: open multi-select zones
        fab.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SelectTimezonesActivity.class)));

        // Initial convert if we already had a destination
        convertDate(userTimeZone, selectedTimeZone);
    }

    // ===== Navigation / actions =====

    public void chooseTimezone(View view) {
        startActivityForResult(new Intent(this, TimeZoneActivity.class), REQ_PICK_TIMEZONE);
    }

    public void showDatePicker(View view) {
        DatePickerFragment dialog = DatePickerFragment.newInstance(localDate);
        dialog.show(getSupportFragmentManager(), "datePicker");
    }

    // Called by DatePickerFragment
    void setLocalDate(int year, int month, int day) {
        Calendar c = Calendar.getInstance();
        c.setTime(localDate);
        c.set(Calendar.YEAR, year);
        c.set(Calendar.MONTH, month);
        c.set(Calendar.DAY_OF_MONTH, day);
        localDate = c.getTime();
        dateButton.setText(DateFormat.getDateInstance().format(localDate));
        convertDate(userTimeZone, selectedTimeZone);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_TIMEZONE && resultCode == RESULT_OK && data != null) {
            String tzId = data.getStringExtra("timezone");
            if (tzId != null) {
                userTimeZone = TimeZone.getTimeZone(tzId);
                timeZoneButton.setText(tzId);
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_USER_TZ, tzId).apply();
                convertDate(userTimeZone, selectedTimeZone);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload custom short list if user changed it
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        Set<String> set = sp.getStringSet(KEY_SELECTED_TZS, null);
        if (set != null) {
            shortListZones.clear();
            shortListZones.addAll(set);
            mainAdapter.notifyDataSetChanged();
        }
    }

    // ===== Conversion (tutorial style) =====
    private void convertDate(TimeZone from, TimeZone to) {
        if (from == null || to == null) {
            convertedTimeTv.setText("00:00");
            convertedDateTv.setText(getString(R.string.label_date));
            return;
        }
        long srcOffset = from.getOffset(localDate.getTime());
        long dstOffset = to.getOffset(localDate.getTime());
        long convertedMillis = localDate.getTime() - (srcOffset - dstOffset);

        Calendar out = Calendar.getInstance();
        out.setTimeInMillis(convertedMillis);

        // Format HH:mm in the destination’s local time
        timeFmt.setTimeZone(TimeZone.getTimeZone("UTC")); // format pure clock off millis baseline
        String hhmm = String.format(Locale.getDefault(), "%02d:%02d",
                out.get(Calendar.HOUR_OF_DAY), out.get(Calendar.MINUTE));

        convertedTimeTv.setText(hhmm);
        convertedDateTv.setText(DateFormat.getDateInstance().format(out.getTime()));
    }
}

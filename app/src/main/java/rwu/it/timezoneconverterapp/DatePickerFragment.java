package rwu.it.timezoneconverterapp;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.widget.DatePicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import java.util.Calendar;
import java.util.Date;

public class DatePickerFragment extends DialogFragment implements DatePickerDialog.OnDateSetListener {

    private static final String ARG_TIME = "arg_time";

    public static DatePickerFragment newInstance(Date date) {
        DatePickerFragment f = new DatePickerFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TIME, date.getTime());
        f.setArguments(b);
        return f;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        long t = getArguments() != null ? getArguments().getLong(ARG_TIME, System.currentTimeMillis()) : System.currentTimeMillis();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        return new DatePickerDialog(requireContext(), this, year, month, day);
    }

    @Override
    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setLocalDate(year, month, dayOfMonth);
        }
    }
}

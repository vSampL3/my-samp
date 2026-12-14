package com.samp.mobile.launcher.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.joom.paranoid.Obfuscate;
import com.samp.mobile.R;
import com.samp.mobile.launcher.MainActivity;
import com.samp.mobile.launcher.util.ButtonAnimator;
@Obfuscate
public class HomeFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        ((MainActivity)getActivity()).hideKeyboard(getActivity());

        int[] linkIds = {R.id.youtube_logo, R.id.discord_logo, R.id.internet_button};
        for (int linkId : linkIds) {
            ImageView linkImage = view.findViewById(linkId);
            linkImage.setOnTouchListener(new ButtonAnimator(getContext(), linkImage));
            linkImage.setOnClickListener(v ->
                    Toast.makeText(requireContext(), "Project links have not been configured yet.", Toast.LENGTH_SHORT).show());
        }

        return view;
    }
}

package com.example.myapplication.ui.map;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.FragmentShakeResultBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.PhotoViews;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.Directions;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.snackbar.Snackbar;

/** One random spot from the map. */
public class ShakeResultFragment extends Fragment {

    private static final String KEY_SPOT = "spotKey";

    private final PhotoRepository photos = new PhotoRepository();
    private FragmentShakeResultBinding binding;
    private MapViewModel viewModel;
    private String spotKey;

    @NonNull
    static Bundle arguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(KEY_SPOT, spotKey);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentShakeResultBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        if (spotKey == null) { // Not null when the user comes back from Spot detail.
            spotKey = (savedInstanceState == null ? requireArguments() : savedInstanceState)
                    .getString(KEY_SPOT);
        }
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        CreditsDialog.showOnClick(binding.credits);
        binding.againButton.setOnClickListener(v -> {
            SpotItem next = viewModel.surprise(spotKey);
            spotKey = next == null ? null : next.getSpotKey();
            show(next);
        });
        show(viewModel.findSpot(spotKey));
    }

    private void show(@Nullable SpotItem spot) {
        // Missing after Android closed the app in the background, because the map is empty then.
        binding.content.setVisibility(spot == null ? View.GONE : View.VISIBLE);
        binding.gone.setVisibility(spot == null ? View.VISIBLE : View.GONE);
        if (spot == null) {
            return;
        }
        Context context = requireContext();
        Photo photo = Photo.ofSpot(spot);
        PhotoViews.show(binding.photo, photo, photos,
                getResources().getDisplayMetrics().widthPixels);
        binding.photo.setContentDescription(photo == null ? getString(R.string.spot_no_photo)
                : getString(R.string.spot_photo, spot.getName()));
        binding.name.setText(spot.getName());
        binding.priceDistance.setText(TextUtils.join(" · ", new String[]{
                SpotText.price(context, spot), SpotText.distance(context, spot)}));
        binding.halal.setText(SpotText.halal(context, spot));
        binding.rating.setText(getString(R.string.rating_label,
                SpotText.rating(context, spot, false)));
        binding.rating.setContentDescription(getString(R.string.rating_label,
                SpotText.rating(context, spot, true)));
        binding.source.setText(SpotText.source(context, spot));
        binding.credits.setVisibility(
                spot.getSource() == SpotSource.GEOAPIFY ? View.VISIBLE : View.GONE);
        binding.detailsButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.spotDetailFragment,
                        SpotDetailFragment.arguments(spot.getSpotKey())));
        binding.directionsButton.setOnClickListener(v -> {
            if (!Directions.open(context, spot.getLatitude(), spot.getLongitude(),
                    spot.getName())) {
                Snackbar.make(binding.getRoot(), R.string.no_maps_app, Snackbar.LENGTH_LONG)
                        .show();
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SPOT, spotKey);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

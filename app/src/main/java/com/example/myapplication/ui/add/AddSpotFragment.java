package com.example.myapplication.ui.add;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentAddSpotBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.model.SpotDraft;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.PhotoField;
import com.example.myapplication.ui.RewardText;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.AccountInput;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.util.PermissionHelper.LocationAccess;
import com.example.myapplication.util.SpotFormat;
import com.example.myapplication.util.SpotInput;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/** The form for a new community spot, or for changing one if it gets a spot key. */
public class AddSpotFragment extends Fragment {

    private static final String ARG_SPOT_KEY = "spotKey";

    private final PhotoField photoField = new PhotoField(this, () -> viewModel().photo);

    private final PermissionHelper permissionHelper =
            new PermissionHelper(this, this::onLocationAccess);

    private FragmentAddSpotBinding binding;
    private LocationPreview locationPreview;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getParentFragmentManager().setFragmentResultListener(LocationPickerFragment.RESULT_KEY,
                this, (key, picked) -> viewModel().setLocation(
                        LocationPickerFragment.latitude(picked),
                        LocationPickerFragment.longitude(picked), null));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentAddSpotBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        StackedRow.apply(binding.priceRow);
        photoField.bind(binding.photoField);
        locationPreview = new LocationPreview(binding.locationMap);
        CreditsDialog.showOnClick(binding.locationCredits);
        binding.currentLocationButton.setOnClickListener(v -> {
            if (PermissionHelper.currentAccess(requireContext()) == LocationAccess.DENIED) {
                permissionHelper.requestLocation();
            } else {
                viewModel().useCurrentLocation();
            }
        });
        binding.pickLocationButton.setOnClickListener(v -> pickOnMap());
        viewModel().getLocation().observe(getViewLifecycleOwner(), this::showLocation);
        setUpEditing();
        viewModel().getSubmission().observe(getViewLifecycleOwner(), this::render);
        binding.saveButton.setOnClickListener(v -> save(false));
        binding.priceUnknown.setOnCheckedChangeListener((box, unknown) -> showPriceFields());
    }

    @NonNull
    private AddSpotViewModel viewModel() {
        return new ViewModelProvider(this).get(AddSpotViewModel.class);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        showPriceFields();
    }

    private void showPriceFields() {
        boolean known = !binding.priceUnknown.isChecked();
        binding.priceMinLayout.setEnabled(known);
        binding.priceMaxLayout.setEnabled(known);
        if (!known) {
            binding.priceMinLayout.setError(null);
            binding.priceMaxLayout.setError(null);
        }
    }

    // ---------- Editing ----------

    @NonNull
    public static Bundle editArguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SPOT_KEY, spotKey);
        return arguments;
    }

    private void setUpEditing() {
        String spotKey = getArguments() == null ? null : getArguments().getString(ARG_SPOT_KEY);
        if (spotKey == null) {
            return;
        }
        binding.title.setText(R.string.title_edit_spot);
        binding.saveButton.setText(R.string.action_save);
        binding.form.setVisibility(View.GONE);
        binding.loadProgress.setVisibility(View.VISIBLE);
        viewModel().edit(spotKey, new AuthRepository(requireContext()).getUid(),
                getResources().getDisplayMetrics().widthPixels);
        viewModel().getOriginal().observe(getViewLifecycleOwner(), spot -> {
            binding.loadProgress.setVisibility(View.GONE);
            binding.form.setVisibility(View.VISIBLE);
            if (viewModel().mustFillForm()) {
                fillForm(spot);
            }
        });
        viewModel().getLoadFailed().observe(getViewLifecycleOwner(), problem -> {
            showMessage(getString(ErrorText.of(problem)));
            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    private void fillForm(SpotItem spot) {
        binding.name.setText(spot.getName());
        binding.description.setText(spot.getDescription());
        binding.priceMin.setText(SpotFormat.input(spot.getPriceMinSen()));
        binding.priceMax.setText(SpotFormat.input(spot.getPriceMaxSen()));
        binding.priceUnknown.setChecked(
                spot.getPriceMinSen() == null && spot.getPriceMaxSen() == null);
        binding.halal.check(spot.getHalalStatus() == HalalStatus.HALAL ? R.id.halal_yes
                : spot.getHalalStatus() == HalalStatus.NON_HALAL ? R.id.halal_no
                : R.id.halal_dont_know);
    }

    // ---------- Location ----------

    private void onLocationAccess(@NonNull LocationAccess access) {
        if (access == LocationAccess.DENIED || access == LocationAccess.DENIED_PERMANENTLY) {
            viewModel().showLocationProblem(R.string.location_denied);
        } else {
            viewModel().useCurrentLocation();
        }
    }

    /** Starts at the chosen location, or else where the Map tab is. */
    private void pickOnMap() {
        double[] position = viewModel().getLocation().getValue().position;
        if (position == null) {
            SearchCentre centre = new ViewModelProvider(requireActivity())
                    .get(MapViewModel.class).getCentre().getValue();
            SearchCentre start = centre == null ? SearchCentre.CAMPUS : centre;
            position = new double[]{start.latitude, start.longitude};
        }
        NavHostFragment.findNavController(this).navigate(R.id.locationPickerFragment,
                LocationPickerFragment.location(position[0], position[1]));
    }

    private void showLocation(@NonNull AddSpotViewModel.Location location) {
        double[] position = location.position;
        int visibility = position == null ? View.GONE : View.VISIBLE;
        binding.locationPreview.setVisibility(visibility);
        binding.locationCredits.setVisibility(visibility);
        binding.currentLocationButton.setEnabled(!location.searching);
        binding.locationText.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.cocoa));
        String text = position == null ? getString(R.string.location_none)
                : chosenText(position, location.accuracyMetres);
        binding.locationText.setText(location.message == 0 ? text
                : getString(location.message) + "\n" + text);
        if (position != null) {
            locationPreview.show(position[0], position[1]);
        }
    }

    private String chosenText(double[] position, @Nullable Float accuracy) {
        String latitude = String.format(Locale.ROOT, "%.5f", position[0]);
        String longitude = String.format(Locale.ROOT, "%.5f", position[1]);
        return accuracy == null ? getString(R.string.location_chosen, latitude, longitude)
                : getString(R.string.location_chosen_accuracy, latitude, longitude,
                        Math.round(accuracy));
    }

    // ---------- Saving ----------

    private void save(boolean allowDuplicate) {
        SpotDraft draft = readForm(viewModel().getLocation().getValue().position);
        if (draft == null) {
            return;
        }
        if (viewModel().photo.isWorking()) {
            showMessage(getString(R.string.photo_still_working));
        } else if (AccountGate.check(requireActivity(), PendingAction.OPEN_ADD)) {
            viewModel().save(draft, new AuthRepository(requireContext()).getUid(),
                    allowDuplicate);
        }
    }

    private void render(@NonNull AddSpotViewModel.Submission submission) {
        binding.progress.setVisibility(submission.working ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!submission.working);
        if (submission.problem != null) {
            showMessage(getString(ErrorText.of(submission.problem)));
            viewModel().messageShown();
        } else if (submission.duplicateName != null) {
            warnAboutDuplicate(submission.duplicateName);
            viewModel().messageShown();
        } else if (submission.savedKey != null) {
            onSaved(submission);
        }
    }

    private void warnAboutDuplicate(String name) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.spot_duplicate_title)
                .setMessage(getString(R.string.spot_duplicate_message, name))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_publish_anyway,
                        (dialog, which) -> save(true))
                .show();
    }

    private void onSaved(AddSpotViewModel.Submission submission) {
        new ViewModelProvider(requireActivity()).get(MapViewModel.class).reloadCommunity();
        if (viewModel().isEditing()) {
            showMessage(getString(R.string.spot_saved));
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        showMessage(RewardText.of(requireContext(), getString(R.string.spot_published),
                submission.reward));
        NavHostFragment.findNavController(this).navigate(R.id.spotDetailFragment,
                SpotDetailFragment.arguments(submission.savedKey),
                new NavOptions.Builder().setPopUpTo(R.id.mapFragment, false).build());
    }

    /** Uses the activity's view, so the message stays when this screen closes. */
    private void showMessage(String message) {
        Snackbar.make(requireActivity().findViewById(R.id.nav_host), message,
                Snackbar.LENGTH_LONG).show();
    }

    /** Returns null after marking what is wrong. */
    @Nullable
    private SpotDraft readForm(@Nullable double[] location) {
        String name = AccountInput.cleanName(binding.name.getText());
        String description = AccountInput.clean(binding.description.getText());
        SpotInput.Result result = SpotInput.check(name, description,
                binding.priceUnknown.isChecked(), String.valueOf(binding.priceMin.getText()),
                String.valueOf(binding.priceMax.getText()), location != null);
        showError(binding.nameLayout, result.nameError);
        showError(binding.descriptionLayout, result.descriptionError);
        showError(binding.priceMinLayout, result.priceMinError);
        showError(binding.priceMaxLayout, result.priceMaxError);
        if (result.locationError != 0) {
            binding.locationText.setText(result.locationError);
            binding.locationText.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.error));
        }
        if (!result.isValid()) {
            return null;
        }
        return new SpotDraft(name, description.isEmpty() ? null : description,
                result.priceMinSen, result.priceMaxSen, selectedHalal(), location[0],
                location[1]);
    }

    private void showError(TextInputLayout field, @StringRes int message) {
        field.setError(message == 0 ? null : getString(message));
    }

    @NonNull
    private HalalStatus selectedHalal() {
        int id = binding.halal.getCheckedChipId();
        return id == R.id.halal_yes ? HalalStatus.HALAL
                : id == R.id.halal_no ? HalalStatus.NON_HALAL : HalalStatus.UNKNOWN;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        locationPreview.cancel();
        binding = null;
    }
}

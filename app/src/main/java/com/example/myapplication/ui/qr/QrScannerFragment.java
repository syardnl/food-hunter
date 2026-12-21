package com.example.myapplication.ui.qr;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentQrScannerBinding;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.util.QrPayloadCodec;
import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.journeyapps.barcodescanner.DefaultDecoderFactory;

import java.util.Collections;

/** Scans the QR code of a food spot. Scanning never checks in and never gives points. */
public class QrScannerFragment extends Fragment {

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> showCamera());

    private FragmentQrScannerBinding binding;
    private boolean torchOn;
    @Nullable
    private Snackbar rejection;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentQrScannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.closeButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        binding.permissionButton.setOnClickListener(
                v -> permission.launch(Manifest.permission.CAMERA));
        binding.settingsButton.setOnClickListener(
                v -> PermissionHelper.openAppSettings(requireContext()));
        binding.scanner.setStatusText("");
        binding.scanner.getBarcodeView().setDecoderFactory(new DefaultDecoderFactory(
                Collections.singletonList(BarcodeFormat.QR_CODE)));
        binding.scanner.decodeContinuous(result -> onScanned(result.getText()));
        setUpTorch();
        if (savedInstanceState == null && !hasPermission()) {
            permission.launch(Manifest.permission.CAMERA);
        }
    }

    /** The camera reports the same code many times a second. */
    private void onScanned(@Nullable String text) {
        NavController navigation = NavHostFragment.findNavController(this);
        NavDestination current = navigation.getCurrentDestination();
        if (current == null || current.getId() != R.id.qrScannerFragment) {
            return; // Already opened.
        }
        String spotKey = QrPayloadCodec.decode(text);
        if (spotKey == null) {
            // Never shows or keeps the text: it could be a payment code.
            if (rejection == null || !rejection.isShownOrQueued()) {
                rejection = Snackbar.make(binding.getRoot(), R.string.scan_rejected,
                        Snackbar.LENGTH_LONG);
                rejection.show();
            }
            return;
        }
        binding.scanner.pause();
        // Replaces the scanner, so Back from the spot returns to the map.
        navigation.navigate(R.id.spotDetailFragment, SpotDetailFragment.arguments(spotKey),
                new NavOptions.Builder().setPopUpTo(R.id.qrScannerFragment, true).build());
    }

    private void setUpTorch() {
        torchOn = false;
        binding.scanner.setTorchListener(new DecoratedBarcodeView.TorchListener() {
            @Override
            public void onTorchOn() {
                showTorch(true);
            }

            @Override
            public void onTorchOff() {
                showTorch(false);
            }
        });
        binding.torchButton.setOnClickListener(v -> {
            if (torchOn) {
                binding.scanner.setTorchOff();
            } else {
                binding.scanner.setTorchOn();
            }
        });
    }

    private void showTorch(boolean on) {
        torchOn = on;
        if (binding != null) {
            binding.torchButton.setText(on ? R.string.scan_torch_off : R.string.scan_torch_on);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        showCamera(); // The user may have changed the permission in the settings.
    }

    private void showCamera() {
        boolean allowed = hasPermission();
        boolean hasTorch = requireContext().getPackageManager()
                .hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
        binding.permissionPanel.setVisibility(allowed ? View.GONE : View.VISIBLE);
        binding.torchButton.setVisibility(allowed && hasTorch ? View.VISIBLE : View.GONE);
        if (allowed && isResumed()) {
            binding.scanner.resume();
        }
    }

    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onPause() {
        binding.scanner.setTorchOff();
        binding.scanner.pause(); // Releases the camera.
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Pausing keeps the listener, so a code that is already waiting would still arrive.
        binding.scanner.getBarcodeView().stopDecoding();
        binding = null;
    }
}

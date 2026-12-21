package com.example.myapplication;

import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.databinding.ActivityMainBinding;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final Set<Integer> DESTINATIONS_WITHOUT_BOTTOM_NAV =
            new HashSet<>(Arrays.asList(
                    R.id.splashFragment,
                    R.id.loginFragment,
                    R.id.signUpFragment,
                    R.id.resetPasswordFragment,
                    R.id.qrScannerFragment,
                    R.id.locationPickerFragment,
                    R.id.editSpotFragment,
                    R.id.reviewFragment));

    private ActivityMainBinding binding;
    private NavController navController;
    private boolean firstScreenChosen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Hold the logo until SplashFragment has routed to Login or Map.
        SplashScreen.installSplashScreen(this)
                .setKeepOnScreenCondition(() -> !firstScreenChosen);
        super.onCreate(savedInstanceState);
        enableLightEdgeToEdge();
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (navHost == null) {
            throw new IllegalStateException("activity_main.xml must contain nav_host");
        }
        navController = navHost.getNavController();
        binding.bottomNav.setOnItemSelectedListener(item -> openTab(item.getItemId()));
        navController.addOnDestinationChangedListener(
                (controller, destination, arguments) -> onDestinationChanged(destination));
    }

    /**
     * Opens a tab directly above Map, so Back from any tab returns to Map. NavigationUI is not used
     * because it pops to the graph's start destination instead of Map.
     */
    private boolean openTab(int tabId) {
        NavDestination current = navController.getCurrentDestination();
        if (current != null && current.getId() == tabId) {
            return true;
        }
        PendingAction action = PendingAction.forDestination(tabId);
        if (action != null && !AccountGate.check(this, action)) {
            return false;
        }
        if (tabId == R.id.mapFragment) {
            return navController.popBackStack(R.id.mapFragment, false);
        }
        navController.navigate(tabId, null, new NavOptions.Builder()
                .setPopUpTo(R.id.mapFragment, false)
                .build());
        return true;
    }

    private void onDestinationChanged(@NonNull NavDestination destination) {
        firstScreenChosen = destination.getId() != R.id.splashFragment;

        boolean showBottomNav = !DESTINATIONS_WITHOUT_BOTTOM_NAV.contains(destination.getId());
        binding.bottomNav.setVisibility(showBottomNav ? View.VISIBLE : View.GONE);
        ViewCompat.requestApplyInsets(binding.main);

        MenuItem tab = binding.bottomNav.getMenu().findItem(destination.getId());
        if (tab != null) {
            tab.setChecked(true);
        }
    }

    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            // The bottom navigation view pads itself for the system bar while it is visible.
            boolean bottomNavVisible = binding.bottomNav.getVisibility() == View.VISIBLE;
            v.setPadding(bars.left, bars.top, bars.right, bottomNavVisible ? 0 : bars.bottom);
            return insets;
        });
    }

    /** The app is light-only, so keep dark bar icons even when the phone is in dark mode. */
    private void enableLightEdgeToEdge() {
        SystemBarStyle style = SystemBarStyle.light(Color.TRANSPARENT,
                getColor(R.color.navigation_bar_scrim_legacy));
        EdgeToEdge.enable(this, style, style);
    }
}

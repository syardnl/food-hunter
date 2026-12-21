package com.example.myapplication.ui.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentSearchBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.NearbyMessageView;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.viewmodel.MapViewModel;

import java.util.Collections;
import java.util.List;

/** Lists the spots that the map has loaded. It never starts a search by itself. */
public class SearchFragment extends Fragment {

    private FragmentSearchBinding binding;
    private MapViewModel viewModel;
    private SpotAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        adapter = new SpotAdapter(spot -> NavHostFragment.findNavController(this).navigate(
                R.id.spotDetailFragment, SpotDetailFragment.arguments(spot.getSpotKey())));
        binding.results.setAdapter(adapter);
        binding.results.setItemAnimator(null);
        CreditsDialog.showOnClick(binding.credits);
        viewModel.getNearby().observe(getViewLifecycleOwner(), nearby -> {
            NearbyMessageView.render(binding.nearby, nearby, viewModel::refresh, this::addSpot);
            showResults();
        });
    }

    private void addSpot() {
        if (AccountGate.check(requireActivity(), PendingAction.OPEN_ADD)) {
            NavHostFragment.findNavController(this).navigate(R.id.addSpotFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.mapFragment, false).build());
        }
    }

    private void showResults() {
        MapViewModel.Nearby nearby = viewModel.getNearby().getValue();
        binding.resultsButton.setVisibility(View.GONE);
        if (nearby.result == null) {
            adapter.submitList(Collections.emptyList());
            binding.resultsCount.setText(nearby.loading ? "" : getString(
                    R.string.search_open_map_first));
            if (!nearby.loading) {
                showButton(R.string.action_open_map, () -> NavHostFragment
                        .findNavController(this).popBackStack(R.id.mapFragment, false));
            }
            return;
        }
        List<SpotItem> all = nearby.result.items;
        List<SpotItem> shown = all;
        adapter.submitList(shown);
        binding.resultsCount.setText(
                getString(R.string.search_count, shown.size(), all.size()));
    }

    private void showButton(int text, @NonNull Runnable onClick) {
        binding.resultsButton.setVisibility(View.VISIBLE);
        binding.resultsButton.setText(text);
        binding.resultsButton.setOnClickListener(v -> onClick.run());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

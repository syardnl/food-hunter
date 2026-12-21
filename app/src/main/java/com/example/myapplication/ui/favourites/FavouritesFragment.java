package com.example.myapplication.ui.favourites;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentFavouritesBinding;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.viewmodel.MapViewModel;

import java.util.List;

/** The signed-in user's saved spots. */
public class FavouritesFragment extends Fragment implements FavouriteAdapter.Listener {

    private FragmentFavouritesBinding binding;
    private FavouritesViewModel viewModel;
    private FavouriteAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentFavouritesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return; // Guests are asked to sign in before they get here.
        }
        MapViewModel map = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        viewModel = new ViewModelProvider(this).get(FavouritesViewModel.class);
        adapter = new FavouriteAdapter(map::withDistance, this);
        binding.list.setAdapter(adapter);
        CreditsDialog.showOnClick(binding.credits);
        binding.retryButton.setOnClickListener(v -> viewModel.start(uid));
        viewModel.getRows().observe(getViewLifecycleOwner(), rows -> render());
        viewModel.getProblem().observe(getViewLifecycleOwner(), problem -> render());
        viewModel.start(uid);
    }

    private void render() {
        List<FavouritesViewModel.Row> rows = viewModel.getRows().getValue();
        Exception problem = viewModel.getProblem().getValue();
        adapter.submitList(rows);
        boolean empty = rows != null && rows.isEmpty();
        binding.progress.setVisibility(
                rows == null && problem == null ? View.VISIBLE : View.GONE);
        binding.message.setVisibility(problem != null ? View.VISIBLE : View.GONE);
        binding.message.setText(ErrorText.of(problem));
        binding.retryButton.setVisibility(problem != null ? View.VISIBLE : View.GONE);
        if (empty && problem == null) {
            EmptyState.show(binding.empty, R.string.favourites_empty,
                    R.string.favourites_empty_hint, R.string.action_open_map, this::openMap);
        } else {
            EmptyState.hide(binding.empty);
        }
    }

    private void openMap() {
        NavHostFragment.findNavController(this).popBackStack(R.id.mapFragment, false);
    }

    @Override
    public void onOpen(@NonNull String spotKey) {
        NavHostFragment.findNavController(this)
                .navigate(R.id.spotDetailFragment, SpotDetailFragment.arguments(spotKey));
    }

    @Override
    public void onRetry(@NonNull String spotKey) {
        viewModel.load(spotKey);
    }

    @Override
    public void onRemove(@NonNull String spotKey) {
        viewModel.remove(spotKey);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.example.valopedia_v2.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.valopedia_v2.R;
import com.example.valopedia_v2.fragments.EventsFragment;
import com.example.valopedia_v2.fragments.MatchesFragment;
import com.example.valopedia_v2.fragments.NewsDetailFragment;
import com.example.valopedia_v2.fragments.NewsFragment;
import com.example.valopedia_v2.fragments.RankingsFragment;
import com.example.valopedia_v2.fragments.StatsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dashboard_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Manage visibility of bottom nav based on fragment
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (currentFragment instanceof NewsDetailFragment) {
                bottomNavigationView.animate().translationY(bottomNavigationView.getHeight() + 100).setDuration(300).start();
            } else {
                bottomNavigationView.animate().translationY(0).setDuration(300).start();
            }
        });

        if (savedInstanceState == null) {
            // Set default fragment to News
            loadFragment(new NewsFragment());
            bottomNavigationView.setSelectedItemId(R.id.nav_news);
        }

        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment fragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_matches) {
                    fragment = new MatchesFragment();
                } else if (itemId == R.id.nav_events) {
                    fragment = new EventsFragment();
                } else if (itemId == R.id.nav_news) {
                    fragment = new NewsFragment();
                } else if (itemId == R.id.nav_rankings) {
                    fragment = new RankingsFragment();
                } else if (itemId == R.id.nav_stats) {
                    fragment = new StatsFragment();
                }

                if (fragment != null) {
                    loadFragment(fragment);
//                    String title = item.getTitle().toString();
//                    String toastMessage = getString(R.string.toast_selected, title);
//                    Toast.makeText(DashboardActivity.this, toastMessage, Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            }
        });

        // Handle back button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                FragmentManager fragmentManager = getSupportFragmentManager();
                if (fragmentManager.getBackStackEntryCount() > 0) {
                    fragmentManager.popBackStack();
                } else {
                    // If no fragment in backstack, finish the activity or let default handle it
                    setEnabled(false);
                    onBackPressed();
                    setEnabled(true);
                }
            }
        });
    }

    private void loadFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();

        // Custom animation: Slide up and Fade in
        transaction.setCustomAnimations(R.anim.fragment_slide_up_fade_in, 0, 0, R.anim.fragment_slide_up_fade_in);

        transaction.replace(R.id.fragment_container, fragment);

        // If it's a detail fragment, add to backstack
        if (fragment instanceof NewsDetailFragment) {
            transaction.addToBackStack(null);
        }

        transaction.commit();
    }
}

package com.example.myapplication.vue;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.controller.CompteRenduController;
import com.example.myapplication.model.CompteRendu;
import com.example.myapplication.vue.adapters.CompteRenduAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Activité permettant à l'enseignant de consulter tous les comptes rendus soumis par les étudiants.
 */
public class ConsulterCRActivity extends AppCompatActivity {

    private ProgressBar progressBarCR;
    private TextView tvEmptyCR;
    private RecyclerView rvComptesRendus;

    private CompteRenduController compteRenduController;
    private CompteRenduAdapter compteRenduAdapter;
    private List<CompteRendu> compteRenduList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consulter_cr);

        compteRenduController = new CompteRenduController();
        compteRenduList = new ArrayList<>();

        init();
        UiMotion.animateScreen(findViewById(android.R.id.content));
        chargerComptesRendus();
    }

    private void init() {
        progressBarCR = findViewById(R.id.progressBarCR);
        tvEmptyCR = findViewById(R.id.tvEmptyCR);
        rvComptesRendus = findViewById(R.id.rvComptesRendus);

        rvComptesRendus.setLayoutManager(new LinearLayoutManager(this));
        compteRenduAdapter = new CompteRenduAdapter(compteRenduList, new CompteRenduAdapter.OnCRClickListener() {
            @Override
            public void onOuvrirCR(CompteRendu cr) {
                if (cr.getUrl() != null && !cr.getUrl().isEmpty()) {
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(cr.getUrl()));
                    startActivity(browserIntent);
                } else {
                    Toast.makeText(ConsulterCRActivity.this, R.string.err_document_url_introuvable, Toast.LENGTH_SHORT).show();
                }
            }
        });
        rvComptesRendus.setAdapter(compteRenduAdapter);
    }

    private void chargerComptesRendus() {
        showLoading(true);
        compteRenduController.recupererTousLesComptesRendus(new CompteRenduController.CompteRenduFetchCallback() {
            @Override
            public void onSuccess(List<CompteRendu> comptesRendus) {
                showLoading(false);
                compteRenduList.clear();
                compteRenduList.addAll(comptesRendus);
                compteRenduAdapter.notifyDataSetChanged();
                updateEmptyView();
            }

            @Override
            public void onFailure(String errorMessage) {
                showLoading(false);
                Toast.makeText(ConsulterCRActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                updateEmptyView();
            }
        });
    }

    private void updateEmptyView() {
        if (compteRenduList.isEmpty()) {
            tvEmptyCR.setVisibility(View.VISIBLE);
            rvComptesRendus.setVisibility(View.GONE);
        } else {
            tvEmptyCR.setVisibility(View.GONE);
            rvComptesRendus.setVisibility(View.VISIBLE);
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBarCR.setVisibility(View.VISIBLE);
            rvComptesRendus.setVisibility(View.GONE);
            tvEmptyCR.setVisibility(View.GONE);
        } else {
            progressBarCR.setVisibility(View.GONE);
        }
    }
}

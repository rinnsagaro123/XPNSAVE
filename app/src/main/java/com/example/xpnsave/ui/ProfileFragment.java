package com.example.xpnsave.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.ui.archive.ArchiveActivity;
import com.example.xpnsave.ui.categories.CategoriesActivity;
import com.example.xpnsave.ui.categories.CategoryMoneyTotalsActivity;
import com.example.xpnsave.ui.help.MoneyMovesHelpDialog;
import com.example.xpnsave.util.AppLockHelper;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.AppLockPrefs;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileFragment extends Fragment {

  private ExpenseRepository repository;
  private SwitchMaterial appLockSwitch;
  private ActivityResultLauncher<String> exportBackupLauncher;
  private ActivityResultLauncher<String[]> importBackupLauncher;
  private TextView profileArchiveSummary;

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    exportBackupLauncher =
        registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"),
            this::onExportBackupResult);
    importBackupLauncher =
        registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::onImportBackupPicked);
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_profile, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    profileArchiveSummary = view.findViewById(R.id.profileArchiveSummary);
    appLockSwitch = view.findViewById(R.id.appLockSwitch);

    view.findViewById(R.id.exportBackupButton).setOnClickListener(v -> startExportBackup());
    view.findViewById(R.id.importBackupButton).setOnClickListener(v -> startImportBackup());
    view.findViewById(R.id.moneyMovesHelpButton)
        .setOnClickListener(v -> MoneyMovesHelpDialog.show(requireContext()));

    appLockSwitch.setOnCheckedChangeListener(null);
    appLockSwitch.setChecked(AppLockPrefs.isLockEnabled(requireContext()));
    appLockSwitch.setOnCheckedChangeListener(
        (buttonView, isChecked) -> {
          if (!buttonView.isPressed()) {
            return;
          }
          if (isChecked) {
            if (!(requireActivity() instanceof androidx.appcompat.app.AppCompatActivity)) {
              appLockSwitch.setChecked(false);
              Toast.makeText(requireContext(), R.string.app_lock_unavailable, Toast.LENGTH_LONG)
                  .show();
              return;
            }
            androidx.appcompat.app.AppCompatActivity activity =
                (androidx.appcompat.app.AppCompatActivity) requireActivity();
            if (!AppLockHelper.canUseDeviceLock(activity)) {
              appLockSwitch.setChecked(false);
              Toast.makeText(requireContext(), R.string.app_lock_unavailable, Toast.LENGTH_LONG)
                  .show();
              return;
            }
          }
          AppLockPrefs.setLockEnabled(requireContext(), isChecked);
          if (isChecked && requireActivity() instanceof com.example.xpnsave.MainActivity) {
            ((com.example.xpnsave.MainActivity) requireActivity()).requireUnlockNow();
          }
        });

    view.findViewById(R.id.openCategories)
        .setOnClickListener(
            v -> startActivity(new Intent(requireContext(), CategoriesActivity.class)));

    view.findViewById(R.id.openCategoryMoneyTotals)
        .setOnClickListener(
            v ->
                startActivity(
                    new Intent(requireContext(), CategoryMoneyTotalsActivity.class)));

    view.findViewById(R.id.openArchive)
        .setOnClickListener(
            v -> startActivity(new Intent(requireContext(), ArchiveActivity.class)));
  }

  @Override
  public void onResume() {
    super.onResume();
    refresh();
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    int archivedCount = repository.getArchivedCount();
    profileArchiveSummary.setText(
        archivedCount == 0
            ? getString(R.string.archive_summary_empty)
            : getString(R.string.archive_summary_count, archivedCount));
  }

  private void startExportBackup() {
    String name =
        "xpnsave-backup-"
            + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date())
            + ".json";
    exportBackupLauncher.launch(name);
  }

  private void onExportBackupResult(@Nullable Uri uri) {
    if (uri == null || repository == null) {
      return;
    }
    try (OutputStream out = requireContext().getContentResolver().openOutputStream(uri)) {
      if (out == null) {
        throw new IllegalStateException("No output stream");
      }
      String json = repository.exportBackupJson();
      out.write(json.getBytes(StandardCharsets.UTF_8));
      Toast.makeText(requireContext(), R.string.backup_exported, Toast.LENGTH_SHORT).show();
    } catch (Exception e) {
      Toast.makeText(requireContext(), R.string.backup_export_failed, Toast.LENGTH_LONG).show();
    }
  }

  private void startImportBackup() {
    importBackupLauncher.launch(new String[] {"application/json", "text/*", "*/*"});
  }

  private void onImportBackupPicked(@Nullable Uri uri) {
    if (uri == null) {
      return;
    }
    DialogUi.show(
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.backup_import_confirm_title)
            .setMessage(R.string.backup_import_confirm_message)
            .setPositiveButton(
                R.string.import_backup,
                (d, w) -> performImport(uri))
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void performImport(Uri uri) {
    if (repository == null) {
      return;
    }
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(
                requireContext().getContentResolver().openInputStream(uri),
                StandardCharsets.UTF_8))) {
      StringBuilder json = new StringBuilder();
      String line;
      while ((line = reader.readLine()) != null) {
        json.append(line).append('\n');
      }
      repository.importBackupJson(json.toString());
      Toast.makeText(requireContext(), R.string.backup_imported, Toast.LENGTH_SHORT).show();
      if (requireActivity() instanceof com.example.xpnsave.MainActivity) {
        com.example.xpnsave.MainActivity activity =
            (com.example.xpnsave.MainActivity) requireActivity();
        activity.reloadCurrentTab();
        activity.refreshHomeIfNeeded();
      }
    } catch (Exception e) {
      Toast.makeText(requireContext(), R.string.backup_import_failed, Toast.LENGTH_LONG).show();
    }
  }
}
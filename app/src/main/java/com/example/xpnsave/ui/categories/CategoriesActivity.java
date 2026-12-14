package com.example.xpnsave.ui.categories;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.ui.CategoryAdapter;
import com.example.xpnsave.ui.ExpenseDialogs;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class CategoriesActivity extends AppCompatActivity implements CategoryAdapter.Listener {

  private ExpenseRepository repository;
  private CategoryAdapter adapter;

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_categories);

    SystemBars.enable(this);
    SystemBars.applyToolbarActivity(
        findViewById(R.id.categoriesRoot),
        findViewById(R.id.categoriesToolbar),
        findViewById(R.id.addCategoryFab));

    repository = ((XpnsaveApp) getApplication()).getRepository();

    RecyclerView list = findViewById(R.id.categoriesList);
    ViewCompat.setOnApplyWindowInsetsListener(
        list,
        (v, insets) -> {
          Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
          v.setPadding(
              v.getPaddingLeft(),
              v.getPaddingTop(),
              v.getPaddingRight(),
              v.getPaddingBottom() + nav.bottom);
          return insets;
        });
    ViewCompat.requestApplyInsets(list);

    MaterialToolbar toolbar = findViewById(R.id.categoriesToolbar);
    toolbar.setNavigationOnClickListener(v -> finish());

    list.setLayoutManager(new LinearLayoutManager(this));
    adapter = new CategoryAdapter();
    adapter.setListener(this);
    list.setAdapter(adapter);

    FloatingActionButton fab = findViewById(R.id.addCategoryFab);
    fab.setOnClickListener(v -> showCategoryDialog(null));
  }

  @Override
  protected void onResume() {
    super.onResume();
    refresh();
  }

  private void refresh() {
    adapter.setItems(repository.getCategories());
  }

  @Override
  public void onOpen(Category category) {
    CategorySpendingDialog.showAllTime(this, repository, category);
  }

  @Override
  public void onEdit(Category category) {
    showCategoryDialog(category);
  }

  @Override
  public void onDelete(Category category) {
    if (!repository.deleteCategory(category)) {
      Toast.makeText(this, R.string.category_in_use, Toast.LENGTH_SHORT).show();
      return;
    }
    refresh();
  }

  private void showCategoryDialog(@Nullable Category existing) {
    ExpenseDialogs.showCategoryDialog(this, repository, existing, this::refresh);
  }
}

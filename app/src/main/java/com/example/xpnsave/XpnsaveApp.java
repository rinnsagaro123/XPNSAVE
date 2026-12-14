package com.example.xpnsave;

import android.app.Application;

import com.example.xpnsave.data.AppDatabase;
import com.example.xpnsave.data.ExpenseRepository;

public class XpnsaveApp extends Application {

  private ExpenseRepository repository;

  @Override
  public void onCreate() {
    super.onCreate();
    AppDatabase database = AppDatabase.getInstance(this);
    repository = new ExpenseRepository(database);
    repository.seedDefaultsIfNeeded();
    repository.processAutomaticPayCycle();
  }

  public ExpenseRepository getRepository() {
    return repository;
  }
}

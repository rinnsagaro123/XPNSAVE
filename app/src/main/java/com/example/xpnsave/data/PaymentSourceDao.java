package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PaymentSourceDao {

  @Query("SELECT * FROM payment_sources ORDER BY name ASC")
  List<PaymentSource> getAll();

  @Query("SELECT COUNT(*) FROM payment_sources")
  int count();

  @Query("SELECT COALESCE(SUM(balance), 0) FROM payment_sources")
  double totalBalance();

  @Query("SELECT * FROM payment_sources WHERE id = :id LIMIT 1")
  PaymentSource getById(long id);

  @Insert
  long insert(PaymentSource source);

  @Update
  void update(PaymentSource source);

  @Delete
  void delete(PaymentSource source);
}

package com.project.friendly_bill.features.expense.repository;

import com.project.friendly_bill.features.expense.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findByGroup_IdOrderByExpenseDateDesc(UUID groupId);
}

package com.flowpay.viewmodel;

import com.flowpay.data.repository.TransactionRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class TransactionViewModel_Factory implements Factory<TransactionViewModel> {
  private final Provider<TransactionRepository> transactionRepositoryProvider;

  public TransactionViewModel_Factory(
      Provider<TransactionRepository> transactionRepositoryProvider) {
    this.transactionRepositoryProvider = transactionRepositoryProvider;
  }

  @Override
  public TransactionViewModel get() {
    return newInstance(transactionRepositoryProvider.get());
  }

  public static TransactionViewModel_Factory create(
      Provider<TransactionRepository> transactionRepositoryProvider) {
    return new TransactionViewModel_Factory(transactionRepositoryProvider);
  }

  public static TransactionViewModel newInstance(TransactionRepository transactionRepository) {
    return new TransactionViewModel(transactionRepository);
  }
}

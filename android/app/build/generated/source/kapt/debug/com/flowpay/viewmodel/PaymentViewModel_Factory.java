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
public final class PaymentViewModel_Factory implements Factory<PaymentViewModel> {
  private final Provider<TransactionRepository> transactionRepositoryProvider;

  public PaymentViewModel_Factory(Provider<TransactionRepository> transactionRepositoryProvider) {
    this.transactionRepositoryProvider = transactionRepositoryProvider;
  }

  @Override
  public PaymentViewModel get() {
    return newInstance(transactionRepositoryProvider.get());
  }

  public static PaymentViewModel_Factory create(
      Provider<TransactionRepository> transactionRepositoryProvider) {
    return new PaymentViewModel_Factory(transactionRepositoryProvider);
  }

  public static PaymentViewModel newInstance(TransactionRepository transactionRepository) {
    return new PaymentViewModel(transactionRepository);
  }
}

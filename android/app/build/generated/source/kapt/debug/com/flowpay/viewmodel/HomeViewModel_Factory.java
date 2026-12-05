package com.flowpay.viewmodel;

import com.flowpay.data.local.TokenRepository;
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
public final class HomeViewModel_Factory implements Factory<HomeViewModel> {
  private final Provider<TransactionRepository> transactionRepositoryProvider;

  private final Provider<TokenRepository> tokenRepositoryProvider;

  public HomeViewModel_Factory(Provider<TransactionRepository> transactionRepositoryProvider,
      Provider<TokenRepository> tokenRepositoryProvider) {
    this.transactionRepositoryProvider = transactionRepositoryProvider;
    this.tokenRepositoryProvider = tokenRepositoryProvider;
  }

  @Override
  public HomeViewModel get() {
    return newInstance(transactionRepositoryProvider.get(), tokenRepositoryProvider.get());
  }

  public static HomeViewModel_Factory create(
      Provider<TransactionRepository> transactionRepositoryProvider,
      Provider<TokenRepository> tokenRepositoryProvider) {
    return new HomeViewModel_Factory(transactionRepositoryProvider, tokenRepositoryProvider);
  }

  public static HomeViewModel newInstance(TransactionRepository transactionRepository,
      TokenRepository tokenRepository) {
    return new HomeViewModel(transactionRepository, tokenRepository);
  }
}

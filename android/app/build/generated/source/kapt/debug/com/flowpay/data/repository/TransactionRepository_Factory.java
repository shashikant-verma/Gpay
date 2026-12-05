package com.flowpay.data.repository;

import com.flowpay.data.api.ApiService;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class TransactionRepository_Factory implements Factory<TransactionRepository> {
  private final Provider<ApiService> apiServiceProvider;

  public TransactionRepository_Factory(Provider<ApiService> apiServiceProvider) {
    this.apiServiceProvider = apiServiceProvider;
  }

  @Override
  public TransactionRepository get() {
    return newInstance(apiServiceProvider.get());
  }

  public static TransactionRepository_Factory create(Provider<ApiService> apiServiceProvider) {
    return new TransactionRepository_Factory(apiServiceProvider);
  }

  public static TransactionRepository newInstance(ApiService apiService) {
    return new TransactionRepository(apiService);
  }
}

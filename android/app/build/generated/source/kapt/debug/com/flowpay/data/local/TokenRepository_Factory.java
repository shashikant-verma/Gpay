package com.flowpay.data.local;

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
public final class TokenRepository_Factory implements Factory<TokenRepository> {
  private final Provider<DataStoreManager> dataStoreManagerProvider;

  public TokenRepository_Factory(Provider<DataStoreManager> dataStoreManagerProvider) {
    this.dataStoreManagerProvider = dataStoreManagerProvider;
  }

  @Override
  public TokenRepository get() {
    return newInstance(dataStoreManagerProvider.get());
  }

  public static TokenRepository_Factory create(
      Provider<DataStoreManager> dataStoreManagerProvider) {
    return new TokenRepository_Factory(dataStoreManagerProvider);
  }

  public static TokenRepository newInstance(DataStoreManager dataStoreManager) {
    return new TokenRepository(dataStoreManager);
  }
}

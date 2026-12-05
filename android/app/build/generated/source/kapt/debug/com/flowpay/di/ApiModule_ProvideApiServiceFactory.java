package com.flowpay.di;

import com.flowpay.data.api.ApiService;
import com.flowpay.data.local.DataStoreManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class ApiModule_ProvideApiServiceFactory implements Factory<ApiService> {
  private final Provider<DataStoreManager> dataStoreManagerProvider;

  public ApiModule_ProvideApiServiceFactory(Provider<DataStoreManager> dataStoreManagerProvider) {
    this.dataStoreManagerProvider = dataStoreManagerProvider;
  }

  @Override
  public ApiService get() {
    return provideApiService(dataStoreManagerProvider.get());
  }

  public static ApiModule_ProvideApiServiceFactory create(
      Provider<DataStoreManager> dataStoreManagerProvider) {
    return new ApiModule_ProvideApiServiceFactory(dataStoreManagerProvider);
  }

  public static ApiService provideApiService(DataStoreManager dataStoreManager) {
    return Preconditions.checkNotNullFromProvides(ApiModule.INSTANCE.provideApiService(dataStoreManager));
  }
}

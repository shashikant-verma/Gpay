package com.flowpay.viewmodel;

import com.flowpay.data.local.DataStoreManager;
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
public final class QRViewModel_Factory implements Factory<QRViewModel> {
  private final Provider<DataStoreManager> dataStoreManagerProvider;

  public QRViewModel_Factory(Provider<DataStoreManager> dataStoreManagerProvider) {
    this.dataStoreManagerProvider = dataStoreManagerProvider;
  }

  @Override
  public QRViewModel get() {
    return newInstance(dataStoreManagerProvider.get());
  }

  public static QRViewModel_Factory create(Provider<DataStoreManager> dataStoreManagerProvider) {
    return new QRViewModel_Factory(dataStoreManagerProvider);
  }

  public static QRViewModel newInstance(DataStoreManager dataStoreManager) {
    return new QRViewModel(dataStoreManager);
  }
}

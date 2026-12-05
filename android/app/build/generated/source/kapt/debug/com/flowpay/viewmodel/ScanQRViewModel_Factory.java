package com.flowpay.viewmodel;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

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
public final class ScanQRViewModel_Factory implements Factory<ScanQRViewModel> {
  @Override
  public ScanQRViewModel get() {
    return newInstance();
  }

  public static ScanQRViewModel_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static ScanQRViewModel newInstance() {
    return new ScanQRViewModel();
  }

  private static final class InstanceHolder {
    private static final ScanQRViewModel_Factory INSTANCE = new ScanQRViewModel_Factory();
  }
}

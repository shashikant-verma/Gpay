package com.flowpay.viewmodel;

import com.flowpay.data.local.TokenRepository;
import com.flowpay.data.repository.AuthRepository;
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
public final class AuthViewModel_Factory implements Factory<AuthViewModel> {
  private final Provider<AuthRepository> authRepositoryProvider;

  private final Provider<TokenRepository> tokenRepositoryProvider;

  public AuthViewModel_Factory(Provider<AuthRepository> authRepositoryProvider,
      Provider<TokenRepository> tokenRepositoryProvider) {
    this.authRepositoryProvider = authRepositoryProvider;
    this.tokenRepositoryProvider = tokenRepositoryProvider;
  }

  @Override
  public AuthViewModel get() {
    return newInstance(authRepositoryProvider.get(), tokenRepositoryProvider.get());
  }

  public static AuthViewModel_Factory create(Provider<AuthRepository> authRepositoryProvider,
      Provider<TokenRepository> tokenRepositoryProvider) {
    return new AuthViewModel_Factory(authRepositoryProvider, tokenRepositoryProvider);
  }

  public static AuthViewModel newInstance(AuthRepository authRepository,
      TokenRepository tokenRepository) {
    return new AuthViewModel(authRepository, tokenRepository);
  }
}

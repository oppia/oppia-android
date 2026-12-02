package org.oppia.android.domain.profile

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.Provides
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.model.Profile
import org.oppia.android.app.model.ProfileDatabase
import org.oppia.android.util.threading.BackgroundDispatcher
import org.oppia.android.util.threading.BlockingDispatcher
import org.robolectric.annotation.Config
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/** Tests the shared cache used for profile metadata. */
@RunWith(AndroidJUnit4::class)
@Config(application = ProfileCacheStoreTest.TestApplication::class)
class ProfileCacheStoreTest {
  @Inject lateinit var profileCacheStore: ProfileCacheStore
  @Inject lateinit var profileCacheStoreProvider: Provider<ProfileCacheStore>

  @Test
  fun testProfileCacheStore_isSingletonAndPersistsProfileDatabase() = runBlocking {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this@ProfileCacheStoreTest)

    assertThat(profileCacheStoreProvider.get()).isSameInstanceAs(profileCacheStore)
    assertThat(profileCacheStore.store.readDataAsync().await())
      .isEqualTo(ProfileDatabase.getDefaultInstance())

    val profile = Profile.newBuilder().setName("Test profile").build()
    profileCacheStore.store.storeDataAsync { database ->
      database.toBuilder().putProfiles(0, profile).build()
    }.await()

    assertThat(profileCacheStore.store.readDataAsync().await().profilesMap[0])
      .isEqualTo(profile)
  }

  @Module
  class TestModule {
    @Provides
    fun provideContext(application: Application): Context = application

    @Provides
    @BackgroundDispatcher
    fun provideBackgroundDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @BlockingDispatcher
    fun provideBlockingDispatcher(): CoroutineDispatcher = Dispatchers.IO
  }

  @Singleton
  @Component(modules = [TestModule::class])
  interface TestApplicationComponent {
    fun inject(profileCacheStoreTest: ProfileCacheStoreTest)

    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder

      fun build(): TestApplicationComponent
    }
  }

  class TestApplication : Application() {
    private val component: TestApplicationComponent by lazy {
      DaggerProfileCacheStoreTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build()
    }

    fun inject(profileCacheStoreTest: ProfileCacheStoreTest) {
      component.inject(profileCacheStoreTest)
    }
  }
}

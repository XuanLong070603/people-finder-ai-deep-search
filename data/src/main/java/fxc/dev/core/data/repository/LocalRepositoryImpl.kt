package fxc.dev.core.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import fxc.dev.common.dispatcher.CoroutineDispatchers
import fxc.dev.common.extension.flow.flowFromSuspend
import fxc.dev.core.data.source.local.dao.CoinDao
import fxc.dev.core.domain.model.Collection
import fxc.dev.core.domain.model.CollectionCoin
import fxc.dev.core.domain.model.Countries
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.utils.loadJSONFromAsset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class LocalRepositoryImpl @Inject constructor(
    private val dispatcher: CoroutineDispatchers,
    private val coinDao: CoinDao
) : LocalRepository {
    override fun getAllCoins(): Flow<List<CollectionCoin>> {
        return coinDao.get()
            .flowOn(dispatcher.io)
    }

    override fun insertCoin(collectionCoin: CollectionCoin)= flowFromSuspend {
        coinDao.insert(collectionCoin)
    }

    override fun deleteCoin(coinObject: CollectionCoin): Flow<Unit> = flowFromSuspend {
        coinDao.delete(coinObject)
    }

    override fun getCollections(): Flow<List<Collection>> {
        return coinDao.getAllCollections()
            .flowOn(dispatcher.io)
    }

    override fun getCollectionById(collectionId: Long): Flow<Collection?> = flow {
        val collection = coinDao.getCollectionById(collectionId)
        emit(collection)
    }

    override fun insertCollection(collection: Collection) = flowFromSuspend {
        coinDao.insertCollection(collection)
    }

    override fun updateCollection(collection: Collection) = flowFromSuspend {
        coinDao.updateCollection(collection)
    }

    override fun deleteCollection(collection: Collection) = flowFromSuspend {
        coinDao.deleteCollection(collection)
    }

    override fun getCountriesDataFromJson(context: Context): Flow<List<Countries>> = flow<List<Countries>> {
        val jsonString = context.loadJSONFromAsset("countries.json")
        val listType = object : TypeToken<List<Countries>>() {}.type
        emit(
            jsonString?.let { Gson().fromJson(jsonString, listType) }
                ?: emptyList(),
        )
    }.flowOn(dispatcher.io)

}

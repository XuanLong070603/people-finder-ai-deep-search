package fxc.dev.core.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import fxc.dev.common.dispatcher.CoroutineDispatchers
import fxc.dev.common.extension.flow.flowFromSuspend
import fxc.dev.core.data.source.local.dao.CoinDao
import fxc.dev.core.data.source.local.dao.StampDao
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.country.Countries
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.stamp.Stamp
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.utils.loadJSONFromAsset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalRepositoryImpl @Inject constructor(
    private val dispatcher: CoroutineDispatchers,
    private val coinDao: CoinDao,
    private val stampDao: StampDao,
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

    override fun insertCollection(collection: Collection) : Flow<Long> = flowFromSuspend {
        coinDao.insertCollection(collection)
    }

    override fun updateCollection(collection: Collection) = flowFromSuspend {
        coinDao.updateCollection(collection)
    }

    override fun deleteCollection(collection: Collection) = flowFromSuspend {
        coinDao.deleteCollection(collection)
    }

    override fun getAllStamps(): Flow<List<Stamp>> {
        return stampDao.get()
            .flowOn(dispatcher.io)
    }

    override fun insertStamp(stamp: Stamp): Flow<Unit> = flowFromSuspend {
        stampDao.insert(stamp)
    }

    override fun deleteStamp(stamp: Stamp): Flow<Unit> = flowFromSuspend {
        stampDao.delete(stamp)
    }

    override fun checkStampExists(id: String): Flow<Boolean> {
        return stampDao.get(id).map {
            it != null
        }.flowOn(dispatcher.io)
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

package com.plat.osmium.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.plat.osmium.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.ui.components.OsmiumTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OtherScreenVM : ViewModel() {
    private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
    val nm = OsmiumApplication.appInstance.networkManager
    val servers: Flow<List<Server>> = repository.allServers
    val files: Flow<List<File>> = repository.flowFilesFromServer(1)


    val t: MutableStateFlow<String> = MutableStateFlow("")
    val tq: Flow<List<TransferQueue>> = repository.transferQueue

    fun ps() = viewModelScope.launch {
        val filesTmp = repository.filesFromServer(1)
        repository.addToTransferQueue(TransferQueue(0, filesTmp[0].id, TransferDirection.Download))
    }

    fun download(file: File) = viewModelScope.launch {
        repository.addToTransferQueue(TransferQueue(0, file.id, TransferDirection.Download))
    }

    fun getFiles(server: Server) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            nm.getFileData(server, viewModelScope)
        }
    }

    fun dropAll() = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val fdao = OsmiumApplication.appInstance.database.fileDao()
            val files = fdao.getAllNow()
            for (f in files){
                fdao.delete(f)
            }

            val cdao = OsmiumApplication.appInstance.database.fileChunkDao()
            val chunks = cdao.getAllNow()
            for (c in chunks){
                cdao.delete(c)
            }
        }
    }
}

@Composable
fun OtherScreen(
    modifier: Modifier = Modifier,
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    bottomNavbar: @Composable () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val vm: OtherScreenVM = viewModel()
    val servers = vm.servers.collectAsState(null).value
    val t = vm.t.collectAsState().value

    val files = vm.files.collectAsState(listOf()).value
    val tq = vm.tq.collectAsState(listOf()).value

    Scaffold(
        modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OsmiumTopBar(
                navBack = navBack,
                title = stringResource(R.string.servers_header_text),
                subtitle = "Test string",
                canNavBack = canNavBack,
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = bottomNavbar
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            item {
                Text(t)
            }
            item {
                TextButton(
                    onClick = {
                        vm.dropAll()
                    }
                ) {
                    Text("DropAll")
                }
            }
            item {
                TextButton(
                    onClick = {
                        if (servers != null)
                            vm.ps()
                    }
                ) {
                    Text("AddTQ")
                }
            }
            item {
                TextButton(
                    onClick = {
                        if (servers != null)
                            vm.getFiles(servers[0])
                    }
                ) {
                    Text("get files")
                }
            }
            items(files.size) { idx ->
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${files[idx].id} - ${files[idx].relativePath}",
                        modifier = Modifier.width(300.dp),
                        maxLines = 1
                    )
                    TextButton(
                        onClick = {
                            vm.download(files[idx])
                        }
                    ) {
                        Text("download")
                    }
                }
            }
            items(tq.size) { idx ->
                Text("${tq[idx].id} - ${tq[idx].fileId} - ${tq[idx].direction}")
            }
        }
    }

}

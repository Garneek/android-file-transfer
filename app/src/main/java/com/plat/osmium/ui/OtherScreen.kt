package com.plat.osmium.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.plat.osmium.R
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.Server
import com.plat.osmium.ui.components.OsmiumTopBar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class OtherScreenVM() : ViewModel() {
  private val repository: OsmiumRepository = OsmiumApplication.appInstance.databaseRepository
  val nm = OsmiumApplication.appInstance.networkManager
  val servers: Flow<List<Server>> = repository.allServers

  val t: MutableStateFlow<String> = MutableStateFlow("")

  fun ps(servers: List<Server>) = viewModelScope.launch {
    nm.pingServers(viewModelScope)
//    (servers[0], {v ->
//      t.value = v
//    },{e ->
//      t.value = e
//    })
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
            if (servers != null)
              vm.ps(servers)
          }
        ) {
          Text("Ping server")
        }
      }
    }
  }

}

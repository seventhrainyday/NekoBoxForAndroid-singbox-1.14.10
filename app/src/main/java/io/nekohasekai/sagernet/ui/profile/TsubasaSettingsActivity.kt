package io.nekohasekai.sagernet.ui.profile

import android.os.Bundle
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceFragmentCompat
import io.nekohasekai.sagernet.R
import io.nekohasekai.sagernet.database.preference.EditTextPreferenceModifiers
import io.nekohasekai.sagernet.fmt.tsubasa.TsubasaBean
import moe.matsuri.nb4a.proxy.PreferenceBinding
import moe.matsuri.nb4a.proxy.PreferenceBindingManager
import moe.matsuri.nb4a.proxy.Type

class TsubasaSettingsActivity : ProfileSettingsActivity<TsubasaBean>() {

    override fun createEntity() = TsubasaBean()

    private val pbm = PreferenceBindingManager()
    private val name = pbm.add(PreferenceBinding(Type.Text, "name"))
    private val serverAddress = pbm.add(PreferenceBinding(Type.Text, "serverAddress"))
    private val serverPort = pbm.add(PreferenceBinding(Type.TextToInt, "serverPort"))
    private val password = pbm.add(PreferenceBinding(Type.Text, "password"))
    private val address = pbm.add(PreferenceBinding(Type.Text, "address"))
    private val dns = pbm.add(PreferenceBinding(Type.Text, "dns"))
    private val mtu = pbm.add(PreferenceBinding(Type.TextToInt, "mtu"))
    private val transport = pbm.add(PreferenceBinding(Type.Text, "transport"))
    private val sni = pbm.add(PreferenceBinding(Type.Text, "sni"))
    private val insecure = pbm.add(PreferenceBinding(Type.Bool, "insecure"))
    private val obfs = pbm.add(PreferenceBinding(Type.Bool, "obfs"))
    private val obfsPrefix = pbm.add(PreferenceBinding(Type.Text, "obfsPrefix"))
    private val look = pbm.add(PreferenceBinding(Type.Text, "look"))
    private val paths = pbm.add(PreferenceBinding(Type.TextToInt, "paths"))
    private val fec = pbm.add(PreferenceBinding(Type.Bool, "fec"))
    private val fecGen = pbm.add(PreferenceBinding(Type.TextToInt, "fecGen"))
    private val fecMin = pbm.add(PreferenceBinding(Type.TextToInt, "fecMin"))
    private val fecTarget = pbm.add(PreferenceBinding(Type.Text, "fecTarget"))
    private val policy = pbm.add(PreferenceBinding(Type.Text, "policy"))
    private val window = pbm.add(PreferenceBinding(Type.Text, "window"))
    private val keepalive = pbm.add(PreferenceBinding(Type.TextToInt, "keepalive"))

    override fun TsubasaBean.init() {
        pbm.writeToCacheAll(this)
    }

    override fun TsubasaBean.serialize() {
        pbm.fromCacheAll(this)
    }

    override fun PreferenceFragmentCompat.createPreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.tsubasa_preferences)
        pbm.setPreferenceFragment(this)

        (serverPort.preference as EditTextPreference)
            .setOnBindEditTextListener(EditTextPreferenceModifiers.Port)
        (password.preference as EditTextPreference).summaryProvider = PasswordSummaryProvider
        (mtu.preference as EditTextPreference).setOnBindEditTextListener(EditTextPreferenceModifiers.Number)
        (paths.preference as EditTextPreference).setOnBindEditTextListener(EditTextPreferenceModifiers.Number)
        (fecGen.preference as EditTextPreference).setOnBindEditTextListener(EditTextPreferenceModifiers.Number)
        (fecMin.preference as EditTextPreference).setOnBindEditTextListener(EditTextPreferenceModifiers.Number)
        (keepalive.preference as EditTextPreference).setOnBindEditTextListener(EditTextPreferenceModifiers.Number)
    }
}

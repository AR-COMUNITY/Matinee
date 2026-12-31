package my.id.arifzyn.matinee.share

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import my.id.arifzyn.matinee.MainActivity
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.online.data.IncomingLink
import my.id.arifzyn.matinee.online.data.firstLink

/** Receives shared text without a screen of its own, and hands the first link to the Online screen. */
@AndroidEntryPoint
class ShareActivity : ComponentActivity() {

    @Inject lateinit var incomingLink: IncomingLink

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        val link = text?.let(::firstLink)
        if (link == null) {
            Toast.makeText(this, R.string.share_no_link, Toast.LENGTH_SHORT).show()
        } else {
            incomingLink.offer(link)
            // Returns to the open app, and closes a player on top of it.
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            )
        }
        finish()
    }
}

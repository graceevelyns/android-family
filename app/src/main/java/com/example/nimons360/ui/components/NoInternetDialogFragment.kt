package com.example.nimons360.ui.components

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.example.nimons360.R

class NoInternetDialogFragment : DialogFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return Dialog(requireContext()).apply {
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(LayoutInflater.from(context).inflate(R.layout.dialog_no_internet, null))
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    companion object {
        private const val TAG = "no_internet_dialog"

        fun show(manager: FragmentManager) {
            if (manager.isStateSaved || manager.findFragmentByTag(TAG) != null) {
                return
            }

            NoInternetDialogFragment().show(manager, TAG)
        }

        fun dismiss(manager: FragmentManager) {
            (manager.findFragmentByTag(TAG) as? DialogFragment)?.dismissAllowingStateLoss()
        }
    }
}

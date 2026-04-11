package com.example.nimons360

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.nimons360.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // TODO: Set up Bottom Navigation and fragment switching for each menu destination.
    }
}